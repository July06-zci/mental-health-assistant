package com.itzw.assistant.DTO.response;

import lombok.Data;

import java.util.List;

/**
 * 数据看板总览响应
 * 结构完全对齐前端 dashboard.vue
 */
@Data
public class DataAnalyticsOverviewDTO {

    private SystemOverview systemOverview;
    private List<EmotionTrendItem> emotionTrend;
    private ConsultationStats consultationStats;
    private UserActiveStats userActiveStats;

    @Data
    public static class SystemOverview {
        private Long totalUsers;
        private Long activeUsers;
        private Long totalDiaries;
        private Long totalNewDiaries;
        private Long totalSessions;
        private Long totalNewSessions;
        private Long avgMoodScore;   // 情绪健康指数(0-100)
    }

    @Data
    public static class EmotionTrendItem {
        private String date;
        private Long avgMoodScore;
        private Long recordCount;
    }

    @Data
    public static class ConsultationStats {
        private Long totalSessions;
        private Long avgDurationMinutes;
        private List<ConsultationDailyItem> dailyTrend;
    }

    @Data
    public static class ConsultationDailyItem {
        private String date;
        private Long consultationCount;
    }

    @Data
    public static class UserActiveStats {
        private List<UserActiveDailyItem> dailyTrend;
    }

    @Data
    public static class UserActiveDailyItem {
        private String date;
        private Long activeCount;
    }
}
