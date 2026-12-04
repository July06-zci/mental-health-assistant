package com.itzw.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 情绪日记实体
 */
@Data
@Builder
@TableName("emotion_diary")
public class EmotionDiary {

    @TableId(type = IdType.AUTO)
    private Long id;

    // 用户ID
    @TableField("user_id")
    private Long userId;

    // 记录日期
    @TableField("diary_date")
    private LocalDate diaryDate;

    // 情绪评分(1-10)
    @TableField("mood_score")
    private Integer moodScore;

    // 睡眠质量(1-5)
    @TableField("sleep_quality")
    private Integer sleepQuality;

    // 压力水平(1-5)
    @TableField("stress_level")
    private Integer stressLevel;

    // 情绪触发因素
    @TableField("emotion_triggers")
    private String emotionTriggers;

    // 日记内容
    @TableField("diary_content")
    private String diaryContent;

    // 主要情绪(快乐/平静/焦虑...)
    @TableField("dominant_emotion")
    private String dominantEmotion;

    // AI情绪分析结果(JSON字符串)
    @TableField("ai_emotion_analysis")
    private String aiEmotionAnalysis;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
