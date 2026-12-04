package com.itzw.assistant.DTO.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 咨询会话分页列表项
 * 字段对齐前端 consultations.vue 表格
 */
@Data
public class ConsultationSessionPageItemResponseDTO {
    private Long id;
    private String sessionTitle;
    private Long userId;
    private String userNickname;
    /** 用户自定义头像（相对路径 uploads/...），为空时前端显示默认青蛙头像 */
    private String userAvatar;
    private String lastMessageContent;
    private Integer messageCount;
    private LocalDateTime lastMessageTime;
    private LocalDateTime startedAt;
}
