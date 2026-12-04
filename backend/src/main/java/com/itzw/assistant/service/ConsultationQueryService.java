package com.itzw.assistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itzw.assistant.DTO.response.ConsultationMessageResponseDTO;
import com.itzw.assistant.DTO.response.ConsultationSessionPageItemResponseDTO;
import com.itzw.assistant.entity.ConsultationMessage;
import com.itzw.assistant.entity.ConsultationSession;
import com.itzw.assistant.entity.User;
import com.itzw.assistant.exception.BusinessException;
import com.itzw.assistant.mapper.ConsultationMessageMapper;
import com.itzw.assistant.mapper.ConsultationSessionMapper;
import com.itzw.assistant.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 咨询记录的查询服务
 *  - 后台：分页查看全部会话、查看任意会话的消息
 *  - 用户端：只看自己的会话（侧边栏历史），可删除自己的会话
 */
@Service
public class ConsultationQueryService {

    @Resource
    private ConsultationSessionMapper sessionMapper;

    @Resource
    private ConsultationMessageMapper messageMapper;

    @Resource
    private UserMapper userMapper;

    /** 后台：全部会话分页 */
    public Page<ConsultationSessionPageItemResponseDTO> pageSessions(long current, long size) {
        return pageSessions(current, size, null);
    }

    /** 用户端：当前用户自己的会话（侧边栏历史） */
    public List<ConsultationSessionPageItemResponseDTO> mySessions(Long userId, int limit) {
        if (userId == null) {
            return Collections.emptyList();
        }
        List<ConsultationSession> sessions = sessionMapper.selectList(
                new LambdaQueryWrapper<ConsultationSession>()
                        .eq(ConsultationSession::getUserId, userId)
                        .orderByDesc(ConsultationSession::getStartedAt)
                        .last("limit " + Math.max(1, Math.min(limit, 100)))
        );
        return toItems(sessions);
    }

    /**
     * @param userId 为空表示后台查询全部；否则只看该用户的会话
     */
    public Page<ConsultationSessionPageItemResponseDTO> pageSessions(long current, long size, Long userId) {
        LambdaQueryWrapper<ConsultationSession> filter = new LambdaQueryWrapper<ConsultationSession>()
                .eq(userId != null, ConsultationSession::getUserId, userId);

        // 1. 总数
        long total = sessionMapper.selectCount(filter);

        Page<ConsultationSessionPageItemResponseDTO> resultPage = new Page<>(current, size, total);
        if (total == 0) {
            resultPage.setRecords(Collections.emptyList());
            return resultPage;
        }

        // 2. 手写 LIMIT 分页（不依赖分页拦截器）
        long offset = (Math.max(current, 1) - 1) * size;
        LambdaQueryWrapper<ConsultationSession> pageWrapper = new LambdaQueryWrapper<ConsultationSession>()
                .eq(userId != null, ConsultationSession::getUserId, userId)
                .orderByDesc(ConsultationSession::getStartedAt)
                .last("limit " + offset + ", " + size);
        List<ConsultationSession> sessionList = sessionMapper.selectList(pageWrapper);

        resultPage.setRecords(toItems(sessionList));
        return resultPage;
    }

    /** 会话消息明细；userId 非空时校验归属 */
    public List<ConsultationMessageResponseDTO> sessionMessages(Long sessionId, Long userId) {
        ConsultationSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BusinessException("会话不存在");
        }
        if (userId != null && !userId.equals(session.getUserId())) {
            throw new BusinessException("无权查看该会话");
        }
        List<ConsultationMessage> messages = messageMapper.selectList(
                new LambdaQueryWrapper<ConsultationMessage>()
                        .eq(ConsultationMessage::getSessionId, sessionId)
                        .orderByAsc(ConsultationMessage::getCreatedAt)
                        .orderByAsc(ConsultationMessage::getId)
        );
        return messages.stream().map(this::convert).collect(Collectors.toList());
    }

    /** 删除自己的会话（连同消息一起删） */
    @Transactional
    public void deleteSession(Long sessionId, Long userId) {
        ConsultationSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BusinessException("会话不存在或已被删除");
        }
        if (userId != null && !userId.equals(session.getUserId())) {
            throw new BusinessException("无权删除该会话");
        }
        messageMapper.delete(new LambdaQueryWrapper<ConsultationMessage>()
                .eq(ConsultationMessage::getSessionId, sessionId));
        sessionMapper.deleteById(sessionId);
    }

    // ---------------- 内部工具 ----------------

    private List<ConsultationSessionPageItemResponseDTO> toItems(List<ConsultationSession> sessionList) {
        if (sessionList.isEmpty()) {
            return Collections.emptyList();
        }
        // 一次性取出所有涉及的用户，避免循环查库
        List<Long> userIds = sessionList.stream()
                .map(ConsultationSession::getUserId).filter(java.util.Objects::nonNull)
                .distinct().collect(Collectors.toList());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        return sessionList.stream().map(session -> {
            ConsultationSessionPageItemResponseDTO dto = new ConsultationSessionPageItemResponseDTO();
            dto.setId(session.getId());
            dto.setSessionTitle(session.getSessionTitle());
            dto.setUserId(session.getUserId());
            dto.setStartedAt(session.getStartedAt());

            User user = userMap.get(session.getUserId());
            dto.setUserNickname(user != null ? user.getDisplayName() : "未知用户");
            dto.setUserAvatar(user != null ? user.getAvatar() : null);

            ConsultationMessage last = getLastMessage(session.getId());
            dto.setLastMessageContent(last != null ? last.getContent() : null);
            dto.setMessageCount(getMessageCount(session.getId()));
            dto.setLastMessageTime(last != null ? last.getCreatedAt() : session.getStartedAt());
            return dto;
        }).collect(Collectors.toList());
    }

    private ConsultationMessageResponseDTO convert(ConsultationMessage message) {
        ConsultationMessageResponseDTO dto = new ConsultationMessageResponseDTO();
        dto.setId(message.getId());
        dto.setSessionId(message.getSessionId());
        dto.setSenderType(message.getSenderType());
        dto.setMessageType(message.getMessageType());
        dto.setContent(message.getContent());
        dto.setEmotionTag(message.getEmotionTag());
        dto.setAiModel(message.getAiModel());
        dto.setCreatedAt(message.getCreatedAt());
        dto.setSenderTypeDesc(message.getSenderTypeDesc());
        dto.setMessageTypeDesc(message.getMessageTypeDesc());
        dto.calculateContentLength();
        return dto;
    }

    private ConsultationMessage getLastMessage(Long sessionId) {
        return messageMapper.selectOne(
                new LambdaQueryWrapper<ConsultationMessage>()
                        .eq(ConsultationMessage::getSessionId, sessionId)
                        .orderByDesc(ConsultationMessage::getCreatedAt)
                        .last("limit 1")
        );
    }

    private Integer getMessageCount(Long sessionId) {
        return messageMapper.selectCount(
                new LambdaQueryWrapper<ConsultationMessage>().eq(ConsultationMessage::getSessionId, sessionId)
        ).intValue();
    }
}
