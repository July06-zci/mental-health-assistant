package com.itzw.assistant.DTO.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户端新增情绪日记的命令对象
 */
@Data
public class EmotionDiaryCreateCommandDTO {

    @NotNull(message = "请选择情绪评分")
    @Min(value = 1, message = "情绪评分最小1分")
    @Max(value = 10, message = "情绪评分最大10分")
    private Integer moodScore;

    @Min(value = 1, message = "睡眠质量最小1分")
    @Max(value = 5, message = "睡眠质量最大5分")
    private Integer sleepQuality;

    @Min(value = 1, message = "压力水平最小1分")
    @Max(value = 5, message = "压力水平最大5分")
    private Integer stressLevel;

    private String emotionTriggers;

    private String diaryContent;

    // 主要情绪：快乐/平静/焦虑/悲伤/愤怒等
    private String dominantEmotion;
}
