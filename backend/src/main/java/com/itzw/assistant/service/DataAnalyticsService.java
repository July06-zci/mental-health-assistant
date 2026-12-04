package com.itzw.assistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.itzw.assistant.DTO.response.DataAnalyticsOverviewDTO;
import com.itzw.assistant.entity.ConsultationMessage;
import com.itzw.assistant.entity.ConsultationSession;
import com.itzw.assistant.entity.EmotionDiary;
import com.itzw.assistant.entity.User;
import com.itzw.assistant.mapper.ConsultationMessageMapper;
import com.itzw.assistant.mapper.ConsultationSessionMapper;
import com.itzw.assistant.mapper.EmotionDiaryMapper;
import com.itzw.assistant.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 数据看板服务
 *
 * 统计内容：
 * 1. 系统概览
 * 2. 最近 7 天情绪趋势
 * 3. 咨询会话统计
 * 4. 最近 7 天用户活跃度
 */
@Service
public class DataAnalyticsService {

    private static final int STAT_DAYS = 7;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final UserMapper userMapper;
    private final EmotionDiaryMapper emotionDiaryMapper;
    private final ConsultationSessionMapper consultationSessionMapper;
    private final ConsultationMessageMapper consultationMessageMapper;

    public DataAnalyticsService(UserMapper userMapper,
                                EmotionDiaryMapper emotionDiaryMapper,
                                ConsultationSessionMapper consultationSessionMapper,
                                ConsultationMessageMapper consultationMessageMapper) {
        this.userMapper = userMapper;
        this.emotionDiaryMapper = emotionDiaryMapper;
        this.consultationSessionMapper = consultationSessionMapper;
        this.consultationMessageMapper = consultationMessageMapper;
    }

    @Transactional(readOnly = true)
    public DataAnalyticsOverviewDTO getOverview() {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate startDate = today.minusDays(STAT_DAYS - 1L);
        LocalDateTime rangeStart = startDate.atStartOfDay();
        LocalDateTime rangeEnd = today.plusDays(1).atStartOfDay();

        DataAnalyticsOverviewDTO dto = new DataAnalyticsOverviewDTO();
        dto.setSystemOverview(systemOverview(today, rangeEnd));
        dto.setEmotionTrend(emotionTrend(rangeStart, rangeEnd, today));
        dto.setConsultationStats(consultationStats(rangeStart, rangeEnd, today));
        dto.setUserActiveStats(userActiveStats(rangeStart, rangeEnd, today));
        return dto;
    }

    // 一、系统概览
    private DataAnalyticsOverviewDTO.SystemOverview systemOverview(
            LocalDate today, LocalDateTime tomorrowStart) {
        LocalDateTime todayStart = today.atStartOfDay();
        DataAnalyticsOverviewDTO.SystemOverview r = new DataAnalyticsOverviewDTO.SystemOverview();

        r.setTotalUsers(safeLong(userMapper.selectCount(null)));
        r.setActiveUsers(safeLong(userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getStatus, 1))));
        r.setTotalDiaries(safeLong(emotionDiaryMapper.selectCount(null)));
        r.setTotalNewDiaries(safeLong(emotionDiaryMapper.selectCount(
                new LambdaQueryWrapper<EmotionDiary>()
                        .ge(EmotionDiary::getCreatedAt, todayStart)
                        .lt(EmotionDiary::getCreatedAt, tomorrowStart))));
        r.setTotalSessions(safeLong(consultationSessionMapper.selectCount(null)));
        r.setTotalNewSessions(safeLong(consultationSessionMapper.selectCount(
                new LambdaQueryWrapper<ConsultationSession>()
                        .ge(ConsultationSession::getStartedAt, todayStart)
                        .lt(ConsultationSession::getStartedAt, tomorrowStart))));

        List<Map<String, Object>> rows = emotionDiaryMapper.selectMaps(
                new QueryWrapper<EmotionDiary>().select("AVG(mood_score) AS avgScore"));
        // 聚合空表时 MyBatis-Plus 会返回 [null]（一行全 NULL 映射为 null 元素），必须判空
        double avg = (rows == null || rows.isEmpty() || rows.get(0) == null)
                ? 0.0 : toDouble(rows.get(0).get("avgScore"));
        r.setAvgMoodScore(toScore(avg));
        return r;
    }

    // 二、最近 7 天情绪趋势
    private List<DataAnalyticsOverviewDTO.EmotionTrendItem> emotionTrend(
            LocalDateTime rangeStart, LocalDateTime rangeEnd, LocalDate today) {
        List<Map<String, Object>> rows = emotionDiaryMapper.selectMaps(
                new QueryWrapper<EmotionDiary>()
                        .select("DATE(created_at) AS statDate",
                                "AVG(mood_score) AS avgScore",
                                "COUNT(*) AS recordCount")
                        .ge("created_at", rangeStart)
                        .lt("created_at", rangeEnd)
                        .groupBy("DATE(created_at)"));

        Map<LocalDate, Map<String, Object>> byDate = indexByDate(rows, "statDate");

        return buildDailyTrend(today, date -> {
            DataAnalyticsOverviewDTO.EmotionTrendItem item = new DataAnalyticsOverviewDTO.EmotionTrendItem();
            item.setDate(date.format(DATE_FORMATTER));
            Map<String, Object> row = byDate.get(date);
            item.setAvgMoodScore(row == null ? 0L : toScore(toDouble(row.get("avgScore"))));
            item.setRecordCount(row == null ? 0L : toLong(row.get("recordCount")));
            return item;
        });
    }

    // 三、咨询会话统计
    private DataAnalyticsOverviewDTO.ConsultationStats consultationStats(
            LocalDateTime rangeStart, LocalDateTime rangeEnd, LocalDate today) {
        DataAnalyticsOverviewDTO.ConsultationStats result = new DataAnalyticsOverviewDTO.ConsultationStats();

        result.setTotalSessions(safeLong(consultationSessionMapper.selectCount(null)));

        Map<Long, LocalDateTime> lastTimeBySession = new HashMap<>();
        List<Map<String, Object>> lastRows = consultationMessageMapper.selectMaps(
                new QueryWrapper<ConsultationMessage>()
                        .select("session_id", "MAX(created_at) AS lastTime")
                        .groupBy("session_id"));
        if (lastRows != null) {
            for (Map<String, Object> row : lastRows) {
                if (row == null) continue;
                Object sid = row.get("session_id");
                LocalDateTime last = toLocalDateTime(row.get("lastTime"));
                if (sid instanceof Number && last != null) {
                    lastTimeBySession.put(((Number) sid).longValue(), last);
                }
            }
        }

        long sumMinutes = 0L, count = 0L;
        for (ConsultationSession s : consultationSessionMapper.selectList(null)) {
            if (s.getId() == null || s.getStartedAt() == null) continue;
            LocalDateTime last = lastTimeBySession.get(s.getId());
            if (last == null || last.isBefore(s.getStartedAt())) continue;
            sumMinutes += Duration.between(s.getStartedAt(), last).toMinutes();
            count++;
        }
        result.setAvgDurationMinutes(count == 0 ? 0L : Math.round((double) sumMinutes / count));

        List<Map<String, Object>> dailyRows = consultationSessionMapper.selectMaps(
                new QueryWrapper<ConsultationSession>()
                        .select("DATE(started_at) AS statDate", "COUNT(*) AS sessionCount")
                        .ge("started_at", rangeStart)
                        .lt("started_at", rangeEnd)
                        .groupBy("DATE(started_at)"));
        Map<LocalDate, Long> countByDate = new HashMap<>();
        if (dailyRows != null) {
            for (Map<String, Object> row : dailyRows) {
                if (row == null) continue;
                LocalDate date = toLocalDate(row.get("statDate"));
                if (date != null) countByDate.put(date, toLong(row.get("sessionCount")));
            }
        }

        List<DataAnalyticsOverviewDTO.ConsultationDailyItem> trend = buildDailyTrend(today, date -> {
            DataAnalyticsOverviewDTO.ConsultationDailyItem item = new DataAnalyticsOverviewDTO.ConsultationDailyItem();
            item.setDate(date.format(DATE_FORMATTER));
            item.setConsultationCount(countByDate.getOrDefault(date, 0L));
            return item;
        });
        result.setDailyTrend(trend);
        return result;
    }

    // 四、每日活跃用户统计
    private DataAnalyticsOverviewDTO.UserActiveStats userActiveStats(
            LocalDateTime rangeStart, LocalDateTime rangeEnd, LocalDate today) {
        Map<LocalDate, Set<Long>> activeByDate = new HashMap<>();

        for (ConsultationSession s : consultationSessionMapper.selectList(
                new LambdaQueryWrapper<ConsultationSession>()
                        .ge(ConsultationSession::getStartedAt, rangeStart)
                        .lt(ConsultationSession::getStartedAt, rangeEnd))) {
            if (s.getStartedAt() == null || s.getUserId() == null) continue;
            activeByDate.computeIfAbsent(s.getStartedAt().toLocalDate(), k -> new HashSet<>())
                    .add(s.getUserId());
        }
        for (EmotionDiary d : emotionDiaryMapper.selectList(
                new LambdaQueryWrapper<EmotionDiary>()
                        .ge(EmotionDiary::getCreatedAt, rangeStart)
                        .lt(EmotionDiary::getCreatedAt, rangeEnd))) {
            if (d.getCreatedAt() == null || d.getUserId() == null) continue;
            activeByDate.computeIfAbsent(d.getCreatedAt().toLocalDate(), k -> new HashSet<>())
                    .add(d.getUserId());
        }

        DataAnalyticsOverviewDTO.UserActiveStats result = new DataAnalyticsOverviewDTO.UserActiveStats();
        result.setDailyTrend(buildDailyTrend(today, date -> {
            DataAnalyticsOverviewDTO.UserActiveDailyItem item = new DataAnalyticsOverviewDTO.UserActiveDailyItem();
            item.setDate(date.format(DATE_FORMATTER));
            Set<Long> users = activeByDate.get(date);
            item.setActiveCount(users == null ? 0L : (long) users.size());
            return item;
        }));
        return result;
    }

    // 五、通用辅助方法
    private static <T> List<T> buildDailyTrend(LocalDate today, Function<LocalDate, T> mapper) {
        List<T> list = new ArrayList<>(STAT_DAYS);
        for (int i = STAT_DAYS - 1; i >= 0; i--) {
            list.add(mapper.apply(today.minusDays(i)));
        }
        return list;
    }

    private static Map<LocalDate, Map<String, Object>> indexByDate(
            List<Map<String, Object>> rows, String dateKey) {
        Map<LocalDate, Map<String, Object>> map = new HashMap<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                if (row == null) continue;
                LocalDate date = toLocalDate(row.get(dateKey));
                if (date != null) map.put(date, row);
            }
        }
        return map;
    }

    private static long safeLong(Long value) { return value == null ? 0L : value; }

    private static long toLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private static double toDouble(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
    }

    /** 1~10 分 → 0~100 分，四舍五入 */
    private static long toScore(double raw) {
        return BigDecimal.valueOf(raw)
                .multiply(BigDecimal.TEN)
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate) return (LocalDate) value;
        if (value instanceof Date) return ((Date) value).toLocalDate();
        if (value instanceof Timestamp) return ((Timestamp) value).toLocalDateTime().toLocalDate();
        if (value instanceof LocalDateTime) return ((LocalDateTime) value).toLocalDate();
        if (value instanceof String) {
            try { return LocalDate.parse((String) value); }
            catch (java.time.format.DateTimeParseException ignored) { return null; }
        }
        return null;
    }

    private static LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDateTime) return (LocalDateTime) value;
        if (value instanceof Timestamp) return ((Timestamp) value).toLocalDateTime();
        if (value instanceof Date) return ((Date) value).toLocalDate().atStartOfDay();
        return null;
    }
}