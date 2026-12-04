package com.itzw.assistant.DTO.response;

import lombok.Data;

import java.util.List;

/**
 * 情绪日记的 AI 洞察结果
 * 存入 emotion_diary.ai_emotion_analysis（JSON 字符串）
 */
@Data
public class EmotionInsightDTO {
    /** 15 字以内的情绪概括，例如"疲惫中带着一点不甘" */
    private String summary;

    /** 0-100 的关怀指数（越高表示状态越好），便于可视化 */
    private Integer score;

    /** 3 个关键词 */
    private List<String> keywords;

    /** 2-3 句温暖的分析（不是诊断） */
    private String analysis;

    /** 2-3 条可以马上行动的小建议 */
    private List<String> suggestions;

    /** 给用户的一句话鼓励 */
    private String encouragement;

    /** 风险提示级别：LOW / MEDIUM / HIGH */
    private String riskLevel;

    private String createdAt;
}
