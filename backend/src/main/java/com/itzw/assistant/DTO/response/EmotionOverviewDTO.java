package com.itzw.assistant.DTO.response;

import lombok.Data;

import java.util.List;

/**
 * 用户端情绪周报：给"情绪日记"页右侧的图表和洞察用
 */
@Data
public class EmotionOverviewDTO {

    /** 最近 N 天趋势（缺数据的天返回 null 分数，前端断点不连线） */
    private List<TrendPoint> trend;

    /** 关键词频次 TOP（来自主情绪 + 触发因素） */
    private List<KeywordCount> emotionDistribution;

    private Integer moodScore;

    /** 本周平均分（0-100），无数据为 null */
    private Integer avgMoodScore;

    /** 本周平均睡眠（1-5，保留一位小数） */
    private Double avgSleepQuality;

    /** 本周平均压力（1-5，保留一位小数） */
    private Double avgStressLevel;

    /** 连续记录天数 */
    private Integer streakDays;

    /** 累计记录天数 */
    private Integer totalDays;

    /** 今天是否已经记录过 */
    private Boolean todayRecorded;

    /** 与上周平均分的差值（正数表示这周更好），无对比数据为 null */
    private Integer weekOverWeek;

    /** 关怀建议（规则生成，保证无 AI 时也有内容） */
    private List<String> tips;

    @Data
    public static class TrendPoint {
        private String date;
        private Integer moodScore;
        private Integer sleepQuality;
        private Integer stressLevel;
        private String dominantEmotion;
    }

    @Data
    public static class KeywordCount {
        private String name;
        private Integer value;
    }
}
