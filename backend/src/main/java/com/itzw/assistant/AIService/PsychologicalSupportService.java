package com.itzw.assistant.AIService;

import com.itzw.assistant.DTO.command.ConsultationSessionCreateDTO;
import com.itzw.assistant.DTO.response.ConsultationMessageResponseDTO;
import com.itzw.assistant.entity.ConsultationSession;
import com.itzw.assistant.exception.BusinessException;
import com.itzw.assistant.service.ConsultationMessageService;
import com.itzw.assistant.service.ConsultationSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 心理陪伴对话服务
 * <p>
 * 关键约定：
 * 1. 会话上下文以「数据库里的消息」为准（进程重启、换设备、恢复历史会话都不会丢），
 *    ChatMemory 只作为同一进程内的加速缓存，不再作为唯一数据源；
 * 2. 启动会话时保存用户首句，并由 AI 生成第一句回应，作为"开场白"落库，
 *    前端恢复历史会话时直接展示，不会出现空对话；
 * 3. 所有会话都必须校验归属，防止越权读到别人的对话。
 */
@Service
public class PsychologicalSupportService {

    private static final Logger log = LoggerFactory.getLogger(PsychologicalSupportService.class);

    /** 送往模型的历史消息条数上限，防止上下文无限增长 */
    private static final int MAX_HISTORY_MESSAGES = 20;

    @Autowired
    @Qualifier("open-ai")
    private ChatClient chatClient;

    @Autowired
    private ChatMemory chatMemory;

    @Autowired
    private ConsultationSessionService consultationSessionService;

    @Autowired
    private ConsultationMessageService consultationMessageService;

    /**
     * 开启一次新的咨询会话：
     * 落库会话 -> 保存用户首句 -> 生成并保存 AI 开场回应 -> 返回会话信息
     */
    public StructOutput.StreamChatSession startSession(Long userId, ConsultationSessionCreateDTO createDTO) {
        if (userId == null) {
            throw new BusinessException("用户未登录");
        }

        ConsultationSession consultationSession = consultationSessionService.createSession(userId, createDTO);
        if (consultationSession == null) {
            throw new BusinessException("用户不存在，无法开始会话");
        }

        Long dbSessionId = consultationSession.getId();
        String firstMessage = createDTO.getInitialMessage().trim();

        // 1. 保存用户首句
        consultationMessageService.saveUserMessage(dbSessionId, firstMessage, null);

        // 1.1 用首句作为会话标题，侧边栏一眼能认出是哪段对话
        consultationSessionService.touch(dbSessionId, firstMessage);

        // 2. 生成开场回应（失败不阻塞会话创建，前端可用兜底文案）
        String greeting = generateOpening(dbSessionId, firstMessage);
        if (greeting == null || greeting.isBlank()) {
            greeting = "我在这里，慢慢说，不着急。你愿意从今天最让你在意的那件事讲起吗？";
        }
        consultationMessageService.saveAiMessage(dbSessionId, greeting, "openai");

        // 3. 写入短期记忆，保证紧接着的对话有上下文（缓存失败不影响主流程）
        String conversationId = buildConversationId(dbSessionId);
        try {
            chatMemory.clear(conversationId);
            chatMemory.add(conversationId, List.of(
                    new UserMessage(firstMessage),
                    new AssistantMessage(greeting)
            ));
        } catch (Exception e) {
            log.debug("写入对话缓存失败（不影响主流程）, sessionId={}", dbSessionId, e);
        }

        long now = System.currentTimeMillis();
        return new StructOutput.StreamChatSession(
                "session_" + dbSessionId,
                userId,
                firstMessage,
                now,
                now + 86400000L,
                2,
                "ACTIVE"
        );
    }

    /** 同步生成开场白（会话创建时只调用一次） */
    private String generateOpening(Long dbSessionId, String firstMessage) {
        try {
            return chatClient.prompt()
                    .system(PromptManage.PSYCHOLOGICAL_SUPPORT_SYSTEM_PROMPT)
                    .user(firstMessage)
                    .call()
                    .content();
        } catch (Exception e) {
            log.warn("生成开场白失败, sessionId={}", dbSessionId, e);
            return null;
        }
    }

    /**
     * 流式对话
     *
     * @param sessionId   形如 session_12 的会话标识
     * @param userMessage 用户这一轮说的话
     * @param userId      当前登录用户（用于校验会话归属）
     */
    public Flux<String> streamPsychologicalChat(String sessionId, String userMessage, Long userId) {
        Long dbSessionId = extractSessionId(sessionId);
        if (dbSessionId == null) {
            return Flux.error(new BusinessException("会话标识格式不正确"));
        }

        ConsultationSession session = consultationSessionService.getById(dbSessionId);
        if (session == null) {
            return Flux.error(new BusinessException("会话不存在或已被删除"));
        }
        if (userId != null && !userId.equals(session.getUserId())) {
            return Flux.error(new BusinessException("无权访问该会话"));
        }

        String conversationId = buildConversationId(dbSessionId);

        // ---------- 1. 上下文：数据库 + 内存缓存合并 ----------
        List<Message> history = buildHistory(dbSessionId, conversationId, userMessage);

        StringBuilder fullResponse = new StringBuilder();

        return chatClient.prompt()
                .system(PromptManage.PSYCHOLOGICAL_SUPPORT_SYSTEM_PROMPT)
                .messages(history)
                .user(userMessage)
                .stream()
                .content()
                .filter(chunk -> chunk != null && !chunk.isEmpty())
                .doOnNext(fullResponse::append)
                .concatWith(Flux.defer(() -> {
                    try {
                        // 用户消息在这轮真正结束时才落库，避免模型报错留下"孤儿"消息
                        consultationMessageService.saveUserMessage(dbSessionId, userMessage, null);
                        consultationMessageService.saveAiMessage(dbSessionId, fullResponse.toString(), "openai");
                        // 首轮对话时顺带把会话标题变得更贴切
                        consultationSessionService.touch(dbSessionId, userMessage);
                        // 同步缓存，供下次请求复用
                        try {
                            chatMemory.add(conversationId, List.of(
                                    new UserMessage(userMessage),
                                    new AssistantMessage(fullResponse.toString())
                            ));
                        } catch (Exception ignore) {
                            // 缓存只是加速，失败不影响对话
                        }
                    } catch (Exception e) {
                        log.error("保存对话消息失败, sessionId={}", dbSessionId, e);
                    }
                    return Flux.<String>empty();
                }))
                .doOnError(err -> log.warn("AI 流式输出异常, sessionId={}", dbSessionId, err))
                .onErrorResume(err -> {
                    // 给前端一句可读的提示，而不是直接断流
                    return Flux.just("\n\n（网络有些波动，回复中断了。可以再发一次，或者稍后再试～）");
                });
    }

    /**
     * 组装历史消息：
     * 数据库里已有的消息是事实来源，缓存只补上数据库还没落库的最后几轮。
     */
    private List<Message> buildHistory(Long dbSessionId, String conversationId, String currentUserMessage) {
        List<Message> history = new ArrayList<>();

        List<ConsultationMessageResponseDTO> dbMessages = consultationMessageService.listBySessionId(dbSessionId);
        int from = Math.max(0, dbMessages.size() - MAX_HISTORY_MESSAGES);
        for (ConsultationMessageResponseDTO dto : dbMessages.subList(from, dbMessages.size())) {
            if (dto.getContent() == null || dto.getContent().isBlank()) {
                continue;
            }
            if (Integer.valueOf(1).equals(dto.getSenderType())) {
                history.add(new UserMessage(dto.getContent()));
            } else {
                history.add(new AssistantMessage(dto.getContent()));
            }
        }

        // 数据库为空时再尝试缓存（例如首轮开场白刚生成完，紧接着的第一句话）
        if (history.isEmpty()) {
            try {
                for (Message m : chatMemory.get(conversationId)) {
                    if (m instanceof SystemMessage) {
                        continue;
                    }
                    history.add(m);
                }
            } catch (Exception ignore) {
                // 缓存不可用不影响主流程
            }
        }

        // 去掉和本轮重复的最后一条用户消息，避免模型看到两遍
        if (!history.isEmpty()) {
            Message last = history.get(history.size() - 1);
            if (last instanceof UserMessage && currentUserMessage.equals(last.getText())) {
                history.remove(history.size() - 1);
            }
        }

        // 只要最近 N 条
        if (history.size() > MAX_HISTORY_MESSAGES) {
            history = new ArrayList<>(history.subList(history.size() - MAX_HISTORY_MESSAGES, history.size()));
        }
        return history;
    }

    private String buildConversationId(Long dbSessionId) {
        return "conversation_session_" + dbSessionId;
    }

    // 获取参数中的sessionId
    public Long extractSessionId(String sessionId) {
        if (sessionId != null && sessionId.startsWith("session_")) {
            try {
                return Long.parseLong(sessionId.substring("session_".length()));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
