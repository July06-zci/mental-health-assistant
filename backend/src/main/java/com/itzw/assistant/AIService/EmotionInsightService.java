package com.itzw.assistant.AIService;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.itzw.assistant.DTO.response.EmotionInsightDTO;
import com.itzw.assistant.entity.EmotionDiary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 情绪日记的 AI 洞察
 * <p>
 * 注意：这里不是"诊断"，只做情绪梳理与陪伴式反馈，
 * 模型不可用时返回规则生成的兜底结果，保证功能不会因为 AI 挂掉而不可用。
 */
@Service
public class EmotionInsightService {

    private static final Logger log = LoggerFactory.getLogger(EmotionInsightService.class);

    private static final String PROMPT = """
            你是一位温和、专业的心理健康陪伴助手，正在阅读一位用户当天的心情记录。
            请基于记录内容给出一段温暖、具体、不说教的反馈。

            严格要求：
            1. 这绝对不是心理诊断，不要使用"抑郁症""焦虑症"等医学结论；
            2. 语气像朋友，先共情，再轻轻给出可执行的小建议；
            3. 如果记录中出现自伤、自杀、绝望等表达，riskLevel 必须是 HIGH，
               并在 analysis 中温和地建议立即联系学校心理咨询中心或拨打心理援助热线 12356；
            4. 只输出 JSON，不要任何解释性文字、不要 markdown 代码块。

            JSON 结构：
            {
              "summary": "12字以内的情绪概括",
              "score": 0-100 的整数（越高表示状态越好）,
              "keywords": ["关键词1","关键词2","关键词3"],
              "analysis": "2-3句分析，80-150字",
              "suggestions": ["建议1","建议2","建议3"],
              "encouragement": "一句鼓励的话，30字以内",
              "riskLevel": "LOW | MEDIUM | HIGH"
            }
            """;

    @Autowired
    @Qualifier("open-ai")
    private ChatClient chatClient;

    public EmotionInsightDTO analyze(EmotionDiary diary) {
        try {
            String userContent = buildUserContent(diary);
            String raw = chatClient.prompt()
                    .system(PROMPT)
                    .user(userContent)
                    .call()
                    .content();
            EmotionInsightDTO parsed = parse(raw);
            if (parsed != null) {
                parsed.setCreatedAt(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                return parsed;
            }
        } catch (Exception e) {
            log.warn("AI 情绪分析失败，使用兜底结果", e);
        }
        return fallback(diary);
    }

    private String buildUserContent(EmotionDiary d) {
        return """
                日期：%s
                情绪评分（1-10）：%s
                主要情绪：%s
                睡眠质量（1-5）：%s
                压力水平（1-5）：%s
                触发因素：%s
                日记内容：%s
                """.formatted(
                d.getDiaryDate(),
                d.getMoodScore() == null ? "未填" : d.getMoodScore(),
                blankTo(d.getDominantEmotion(), "未填"),
                d.getSleepQuality() == null ? "未填" : d.getSleepQuality(),
                d.getStressLevel() == null ? "未填" : d.getStressLevel(),
                blankTo(d.getEmotionTriggers(), "未填"),
                blankTo(d.getDiaryContent(), "未填")
        );
    }

    private EmotionInsightDTO parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim();
        // 去掉 ```json ``` 包裹
        if (text.startsWith("```")) {
            text = text.replaceAll("^```(?:json)?", "").replaceAll("```$", "").trim();
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        JSONObject obj = JSONUtil.parseObj(text.substring(start, end + 1));

        EmotionInsightDTO dto = new EmotionInsightDTO();
        dto.setSummary(obj.getStr("summary", "今天的心情"));
        dto.setScore(clamp(obj.getInt("score", 60)));
        dto.setAnalysis(obj.getStr("analysis", ""));
        dto.setEncouragement(obj.getStr("encouragement", "你愿意记录自己，就已经在照顾自己了。"));
        dto.setRiskLevel(normalizeRisk(obj.getStr("riskLevel", "LOW")));

        List<String> keywords = obj.getJSONArray("keywords") == null
                ? new ArrayList<>() : obj.getJSONArray("keywords").toList(String.class);
        dto.setKeywords(keywords);

        List<String> suggestions = obj.getJSONArray("suggestions") == null
                ? new ArrayList<>() : obj.getJSONArray("suggestions").toList(String.class);
        dto.setSuggestions(suggestions);

        if (dto.getAnalysis().isBlank()) {
            return null;
        }
        return dto;
    }

    /** 规则兜底：即使没有 AI，也给出合理的洞察 */
    public EmotionInsightDTO fallback(EmotionDiary d) {
        int mood = d.getMoodScore() == null ? 5 : d.getMoodScore();
        int sleep = d.getSleepQuality() == null ? 3 : d.getSleepQuality();
        int stress = d.getStressLevel() == null ? 3 : d.getStressLevel();

        EmotionInsightDTO dto = new EmotionInsightDTO();
        dto.setScore(clamp(mood * 8 + sleep * 4 + (6 - stress) * 4));
        dto.setSummary(mood >= 7 ? "今天的状态还不错" : mood >= 5 ? "有点起伏的一天" : "今天有些辛苦");
        dto.setKeywords(simpleKeywords(d));
        dto.setAnalysis("从你今天的记录来看，情绪大概在 %d/10，睡眠 %d/5，压力 %d/5。%s 情绪有起伏是很正常的，"
                .formatted(mood, sleep, stress,
                        sleep <= 2 ? "睡眠偏少往往会让情绪更容易波动，" : "")
                        + "把它写下来本身就已经是在照顾自己了。");
        dto.setSuggestions(List.of(
                sleep <= 2 ? "今晚试着比平时早半小时放下手机" : "保持现在的作息节奏，别让小疲惫积累",
                "找一件 10 分钟就能完成的小事，做完给自己一点肯定",
                "如果愿意，可以和信任的人说说今天的感受"
        ));
        dto.setEncouragement(mood >= 7 ? "这份好状态，值得被记住。" : "慢慢来，你已经在往前走了。");
        dto.setRiskLevel(mood <= 2 && stress >= 4 ? "MEDIUM" : "LOW");
        dto.setCreatedAt(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        return dto;
    }

    private List<String> simpleKeywords(EmotionDiary d) {
        List<String> list = new ArrayList<>();
        if (d.getDominantEmotion() != null && !d.getDominantEmotion().isBlank()) {
            list.add(d.getDominantEmotion());
        }
        if (d.getSleepQuality() != null && d.getSleepQuality() <= 2) {
            list.add("睡眠不足");
        }
        if (d.getStressLevel() != null && d.getStressLevel() >= 4) {
            list.add("压力偏大");
        }
        if (list.isEmpty()) {
            list.add("日常");
        }
        return list;
    }

    private String normalizeRisk(String risk) {
        if (risk == null) {
            return "LOW";
        }
        String upper = risk.toUpperCase();
        return switch (upper) {
            case "HIGH", "MEDIUM" -> upper;
            default -> "LOW";
        };
    }

    private int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    private String blankTo(String v, String def) {
        return v == null || v.isBlank() ? def : v;
    }
}
