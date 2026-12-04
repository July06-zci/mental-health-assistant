package com.itzw.assistant.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

    /**
     * 短期记忆缓存。
     * <p>
     * 注意：这里只提供 ChatMemory Bean 作为「可选缓存」，
     * 不再把它注册成 ChatClient 的默认 advisor。
     * 原因：Spring AI 2.x 的 MessageChatMemoryAdvisor 强制要求每次调用都带
     * conversationId（否则抛 "conversationId cannot be null"），
     * 而本项目的对话上下文以数据库消息为准（见 PsychologicalSupportService），
     * 由业务代码显式组装 history，不依赖 advisor 隐式注入。
     */
    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(30) // 保留最新30条消息
                .build();
    }

    @Bean("open-ai")
    public ChatClient openAiChatClient(OpenAiChatModel openAiChatModel) {
        return ChatClient.builder(openAiChatModel)
                .defaultSystem("你是一个专业的心理疏导师，温和耐心，善于倾听，能够提供专业的心理支持和建议")
                .build();
    }
}
