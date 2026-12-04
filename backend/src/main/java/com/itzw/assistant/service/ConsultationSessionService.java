package com.itzw.assistant.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.itzw.assistant.DTO.command.ConsultationSessionCreateDTO;
import com.itzw.assistant.entity.ConsultationSession;
import com.itzw.assistant.entity.User;
import com.itzw.assistant.mapper.ConsultationSessionMapper;
import com.itzw.assistant.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ConsultationSessionService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ConsultationSessionMapper consultationSessionMapper;

    public ConsultationSession createSession(Long userId, ConsultationSessionCreateDTO createDTO) {
        // 验证用户是否存在
        User user = userMapper.selectById(userId);
        if (user != null) {
            // 创建会话记录
            ConsultationSession session = ConsultationSession.builder()
                    .userId(userId)
                    .sessionTitle(createDTO.getSessionTitle())
                    .startedAt(LocalDateTime.now())
                    .build();

            // 如果未提供标题
            if (StrUtil.isBlank(createDTO.getSessionTitle())) {
                session.setSessionTitle("心理AI助手 - " + DateUtil.format(LocalDateTime.now(),"MM-dd HH:mm"));
            }

            // 插入记录
            consultationSessionMapper.insert(session);
            return session;
        }
        return null;
    }

    public ConsultationSession getById(Long sessionId) {
        if (sessionId == null) {
            return null;
        }
        return consultationSessionMapper.selectById(sessionId);
    }

    /**
     * 会话标题更新：
     * 只有标题还是「默认标题」（心理AI助手 - MM-dd HH:mm）时才用用户消息替换，
     * 一旦替换过就不再覆盖——否则每轮对话都会把侧边栏标题刷成最后一句，反而更难识别。
     */
    public void touch(Long sessionId, String userMessage) {
        ConsultationSession session = getById(sessionId);
        if (session == null || StrUtil.isBlank(userMessage)) {
            return;
        }
        String title = session.getSessionTitle();
        boolean isDefaultTitle = StrUtil.isBlank(title) || title.startsWith("心理AI助手");
        if (!isDefaultTitle) {
            return;
        }
        String newTitle = userMessage.replaceAll("\\s+", " ").trim();
        if (newTitle.isEmpty()) {
            return;
        }
        if (newTitle.length() > 24) {
            newTitle = newTitle.substring(0, 24) + "…";
        }
        session.setSessionTitle(newTitle);
        consultationSessionMapper.updateById(session);
    }
}
