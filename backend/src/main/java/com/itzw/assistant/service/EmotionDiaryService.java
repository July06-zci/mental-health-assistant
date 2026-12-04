package com.itzw.assistant.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itzw.assistant.AIService.EmotionInsightService;
import com.itzw.assistant.DTO.command.EmotionDiaryCreateCommandDTO;
import com.itzw.assistant.DTO.response.EmotionDiaryPageItemResponseDTO;
import com.itzw.assistant.DTO.response.EmotionOverviewDTO;
import com.itzw.assistant.entity.EmotionDiary;
import com.itzw.assistant.entity.User;
import com.itzw.assistant.exception.BusinessException;
import com.itzw.assistant.mapper.EmotionDiaryMapper;
import com.itzw.assistant.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 情绪日记服务
 * 一个模块同时服务两个入口：
 *   1) 后台管理（/api/emotion-diary/admin/**）——查所有用户的日记、删除
 *   2) 用户端（/api/emotion-diary/**）——当前用户记录/查询/更新/删除自己的日记、AI 洞察、周报
 */
@Service
public class EmotionDiaryService {

    @Resource
    private EmotionDiaryMapper diaryMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private EmotionInsightService emotionInsightService;

    // ---------------- 后台：分页 ----------------

    public Page<EmotionDiaryPageItemResponseDTO> adminPage(long current, long size,
                                                           Long userId, String moodScoreRange) {
        java.util.function.Function<LambdaQueryWrapper<EmotionDiary>, LambdaQueryWrapper<EmotionDiary>> buildFilter = (wrapper) -> {
            wrapper.eq(userId != null, EmotionDiary::getUserId, userId);
            // 解析评分范围，例如 "1-3" / "4-6" / "7-10"
            if (StringUtils.hasText(moodScoreRange) && moodScoreRange.contains("-")) {
                String[] range = moodScoreRange.split("-");
                wrapper.between(EmotionDiary::getMoodScore, Integer.parseInt(range[0]), Integer.parseInt(range[1]));
            }
            return wrapper;
        };

        long total = diaryMapper.selectCount(buildFilter.apply(new LambdaQueryWrapper<>()));

        Page<EmotionDiaryPageItemResponseDTO> resultPage = new Page<>(current, size, total);
        if (total == 0) {
            resultPage.setRecords(java.util.Collections.emptyList());
            return resultPage;
        }

        long offset = (Math.max(current, 1) - 1) * size;
        LambdaQueryWrapper<EmotionDiary> pageWrapper = buildFilter.apply(new LambdaQueryWrapper<>())
                .orderByDesc(EmotionDiary::getCreatedAt)
                .last("limit " + offset + ", " + size);
        List<EmotionDiary> diaryList = diaryMapper.selectList(pageWrapper);

        List<Long> userIds = diaryList.stream().map(EmotionDiary::getUserId).distinct().collect(Collectors.toList());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<EmotionDiaryPageItemResponseDTO> records = diaryList.stream().map(d -> {
            EmotionDiaryPageItemResponseDTO dto = new EmotionDiaryPageItemResponseDTO();
            dto.setId(d.getId());
            dto.setUserId(d.getUserId());
            User u = userMap.get(d.getUserId());
            if (u != null) {
                dto.setUsername(u.getUsername());
                dto.setNickname(u.getDisplayName());
                dto.setAvatar(u.getAvatar());
            }
            dto.setDiaryDate(d.getDiaryDate());
            dto.setMoodScore(d.getMoodScore());
            dto.setSleepQuality(d.getSleepQuality());
            dto.setStressLevel(d.getStressLevel());
            dto.setEmotionTriggers(d.getEmotionTriggers());
            dto.setDiaryContent(d.getDiaryContent());
            dto.setDominantEmotion(d.getDominantEmotion());
            dto.setAiEmotionAnalysis(d.getAiEmotionAnalysis());
            dto.setCreatedAt(d.getCreatedAt());
            dto.setUpdatedAt(d.getUpdatedAt());
            return dto;
        }).collect(Collectors.toList());

        resultPage.setRecords(records);
        return resultPage;
    }

    // ---------------- 后台：删除 ----------------

    public void delete(Long id) {
        diaryMapper.deleteById(id);
    }

    // ---------------- 用户端：新增 / 更新 ----------------

    /**
     * 记录当天心情。
     * 兼容两种交互：
     *  - allowUpdate=false：同一天只能记一次，重复记录直接报错（原有行为）
     *  - allowUpdate=true ：同一天已有记录时覆盖更新（前端"修改今天的记录"用）
     */
    public Long create(Long userId, EmotionDiaryCreateCommandDTO command, boolean allowUpdate) {
        EmotionDiary exist = findToday(userId);

        if (exist != null && !allowUpdate) {
            throw new BusinessException("今天已经记录过情绪日记了，可以直接修改今天那条");
        }

        EmotionDiary diary = exist != null ? exist : EmotionDiary.builder()
                .userId(userId)
                .diaryDate(LocalDate.now())
                .createdAt(LocalDateTime.now())
                .build();

        diary.setMoodScore(command.getMoodScore());
        diary.setSleepQuality(command.getSleepQuality());
        diary.setStressLevel(command.getStressLevel());
        diary.setEmotionTriggers(command.getEmotionTriggers());
        diary.setDiaryContent(command.getDiaryContent());
        diary.setDominantEmotion(command.getDominantEmotion());
        diary.setUpdatedAt(LocalDateTime.now());

        // AI 洞察（失败自动兜底，不影响保存）
        try {
            diary.setAiEmotionAnalysis(JSONUtil.toJsonStr(emotionInsightService.analyze(diary)));
        } catch (Exception ignore) {
            // 兜底已在 service 内处理，这里只做保护
        }

        if (exist == null) {
            diaryMapper.insert(diary);
        } else {
            diaryMapper.updateById(diary);
        }
        return diary.getId();
    }

    public void deleteMy(Long id, Long userId) {
        EmotionDiary diary = diaryMapper.selectById(id);
        if (diary == null) {
            throw new BusinessException("记录不存在");
        }
        if (!Objects.equals(diary.getUserId(), userId)) {
            throw new BusinessException("无权删除他人的记录");
        }
        diaryMapper.deleteById(id);
    }

    /** 重新生成某条记录的 AI 洞察 */
    public String reAnalyze(Long id, Long userId) {
        EmotionDiary diary = diaryMapper.selectById(id);
        if (diary == null || !Objects.equals(diary.getUserId(), userId)) {
            throw new BusinessException("记录不存在");
        }
        String json = JSONUtil.toJsonStr(emotionInsightService.analyze(diary));
        diary.setAiEmotionAnalysis(json);
        diary.setUpdatedAt(LocalDateTime.now());
        diaryMapper.updateById(diary);
        return json;
    }

    // ---------------- 用户端：查询 ----------------

    public List<EmotionDiary> myDiaries(Long userId) {
        return diaryMapper.selectList(
                new LambdaQueryWrapper<EmotionDiary>()
                        .eq(EmotionDiary::getUserId, userId)
                        .orderByDesc(EmotionDiary::getDiaryDate)
        );
    }

    /**
     * 情绪周报：趋势 / 分布 / 均值 / 连续天数 / 建议
     */
    public EmotionOverviewDTO overview(Long userId, int days) {
        int span = Math.max(7, Math.min(days <= 0 ? 14 : days, 60));
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(span - 1L);

        List<EmotionDiary> all = diaryMapper.selectList(
                new LambdaQueryWrapper<EmotionDiary>()
                        .eq(EmotionDiary::getUserId, userId)
                        .ge(EmotionDiary::getDiaryDate, start.minusDays(7))
                        .orderByAsc(EmotionDiary::getDiaryDate)
        );

        Map<LocalDate, EmotionDiary> byDate = all.stream()
                .collect(Collectors.toMap(EmotionDiary::getDiaryDate, Function.identity(), (a, b) -> a));

        EmotionOverviewDTO dto = new EmotionOverviewDTO();

        // 1. 趋势
        List<EmotionOverviewDTO.TrendPoint> trend = new ArrayList<>();
        for (int i = span - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            EmotionOverviewDTO.TrendPoint p = new EmotionOverviewDTO.TrendPoint();
            p.setDate(d.toString());
            EmotionDiary diary = byDate.get(d);
            if (diary != null) {
                p.setMoodScore(diary.getMoodScore());
                p.setSleepQuality(diary.getSleepQuality());
                p.setStressLevel(diary.getStressLevel());
                p.setDominantEmotion(diary.getDominantEmotion());
            }
            trend.add(p);
        }
        dto.setTrend(trend);

        // 2. 本周（近 7 天）数据
        List<EmotionDiary> week = all.stream()
                .filter(d -> !d.getDiaryDate().isBefore(today.minusDays(6)))
                .toList();
        dto.setAvgMoodScore(avg(week.stream().map(EmotionDiary::getMoodScore).filter(Objects::nonNull).toList(), true));
        dto.setAvgSleepQuality(avgDecimal(week.stream().map(EmotionDiary::getSleepQuality).filter(Objects::nonNull).toList()));
        dto.setAvgStressLevel(avgDecimal(week.stream().map(EmotionDiary::getStressLevel).filter(Objects::nonNull).toList()));

        // 3. 环比上周
        List<EmotionDiary> lastWeek = all.stream()
                .filter(d -> d.getDiaryDate().isBefore(today.minusDays(6)))
                .toList();
        Integer thisAvg = dto.getAvgMoodScore();
        Integer lastAvg = avg(lastWeek.stream().map(EmotionDiary::getMoodScore).filter(Objects::nonNull).toList(), true);
        dto.setWeekOverWeek(thisAvg != null && lastAvg != null ? thisAvg - lastAvg : null);

        // 4. 今日是否已记录
        EmotionDiary todayDiary = byDate.get(today);
        dto.setTodayRecorded(todayDiary != null);
        dto.setMoodScore(todayDiary != null ? todayDiary.getMoodScore() : null);

        // 5. 情绪关键词分布（主情绪 + 触发因素）
        Map<String, Integer> counter = new LinkedHashMap<>();
        for (EmotionDiary d : all) {
            if (StringUtils.hasText(d.getDominantEmotion())) {
                counter.merge(d.getDominantEmotion().trim(), 1, Integer::sum);
            }
            if (StringUtils.hasText(d.getEmotionTriggers())) {
                for (String t : d.getEmotionTriggers().split("[,，、;；\\s]+")) {
                    String key = t.trim();
                    if (key.length() >= 2 && key.length() <= 10) {
                        counter.merge(key, 1, Integer::sum);
                    }
                }
            }
        }
        List<EmotionOverviewDTO.KeywordCount> dist = counter.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(8)
                .map(e -> {
                    EmotionOverviewDTO.KeywordCount k = new EmotionOverviewDTO.KeywordCount();
                    k.setName(e.getKey());
                    k.setValue(e.getValue());
                    return k;
                })
                .collect(Collectors.toList());
        dto.setEmotionDistribution(dist);

        // 6. 连续记录天数 / 累计天数
        dto.setTotalDays((int) all.stream().map(EmotionDiary::getDiaryDate).distinct().count());
        int streak = 0;
        LocalDate cursor = byDate.containsKey(today) ? today : today.minusDays(1);
        while (byDate.containsKey(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        dto.setStreakDays(streak);

        // 7. 关怀建议
        dto.setTips(buildTips(dto));
        return dto;
    }

    // ---------------- 内部工具 ----------------

    private EmotionDiary findToday(Long userId) {
        return diaryMapper.selectOne(
                new LambdaQueryWrapper<EmotionDiary>()
                        .eq(EmotionDiary::getUserId, userId)
                        .eq(EmotionDiary::getDiaryDate, LocalDate.now())
                        .last("limit 1")
        );
    }

    private Integer avg(List<Integer> values, boolean scaleToHundred) {
        if (values.isEmpty()) {
            return null;
        }
        double mean = values.stream().mapToInt(Integer::intValue).average().orElse(0);
        double result = scaleToHundred ? mean * 10 : mean;
        return (int) Math.round(result);
    }

    private Double avgDecimal(List<Integer> values) {
        if (values.isEmpty()) {
            return null;
        }
        return BigDecimal.valueOf(values.stream().mapToInt(Integer::intValue).average().orElse(0))
                .setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private List<String> buildTips(EmotionOverviewDTO dto) {
        List<String> tips = new ArrayList<>();
        if (dto.getAvgStressLevel() != null && dto.getAvgStressLevel() >= 3.5) {
            tips.add("这周压力偏高，试着每天留 10 分钟给自己，哪怕只是发呆。");
        }
        if (dto.getAvgSleepQuality() != null && dto.getAvgSleepQuality() <= 2.5) {
            tips.add("睡眠质量偏低，睡前 1 小时尽量不刷手机，会让情绪更稳一些。");
        }
        if (dto.getStreakDays() != null && dto.getStreakDays() >= 3) {
            tips.add("已经连续记录 " + dto.getStreakDays() + " 天啦，这份坚持本身就很了不起。");
        }
        if (dto.getWeekOverWeek() != null && dto.getWeekOverWeek() > 0) {
            tips.add("情绪指数比上周回升了 " + dto.getWeekOverWeek() + "，说明你的调整正在起作用。");
        }
        if (dto.getWeekOverWeek() != null && dto.getWeekOverWeek() < 0) {
            tips.add("这周比上周稍低一些，不必苛责自己，允许状态有起伏。");
        }
        if (dto.getTotalDays() != null && dto.getTotalDays() < 2) {
            tips.add("多记录几次，就能看到属于你自己的情绪规律了。");
        }
        if (tips.isEmpty()) {
            tips.add("保持现在的节奏，继续记录，你会越来越懂自己。");
        }
        return tips;
    }
}
