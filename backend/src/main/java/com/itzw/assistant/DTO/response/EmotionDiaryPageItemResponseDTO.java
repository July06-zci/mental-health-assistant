package com.itzw.assistant.DTO.response;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 情绪日记后台分页列表项
 * 字段对齐前端 emotional.vue 的表格列
 */
@Data
public class EmotionDiaryPageItemResponseDTO {
    private Long id;
    private Long userId;
    private String username;
    private String nickname;
    /** 用户自定义头像（相对路径 uploads/...），为空时前端显示默认青蛙头像 */
    private String avatar;
    private LocalDate diaryDate;
    private Integer moodScore;
    private Integer sleepQuality;
    private Integer stressLevel;
    private String emotionTriggers;
    private String diaryContent;
    private String dominantEmotion;
    private String aiEmotionAnalysis;   // JSON字符串，前端会 JSON.parse
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
