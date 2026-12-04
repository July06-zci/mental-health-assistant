package com.itzw.assistant.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itzw.assistant.DTO.command.EmotionDiaryCreateCommandDTO;
import com.itzw.assistant.DTO.response.EmotionDiaryPageItemResponseDTO;
import com.itzw.assistant.DTO.response.EmotionOverviewDTO;
import com.itzw.assistant.common.Result;
import com.itzw.assistant.entity.EmotionDiary;
import com.itzw.assistant.service.EmotionDiaryService;
import com.itzw.assistant.util.JwtTokenUtil;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 情绪日记接口
 *  - /api/emotion-diary/admin/**  ：后台管理（查所有用户、删除）
 *  - /api/emotion-diary/**        ：用户端（记录/查询/更新/删除自己的、AI 洞察、周报）
 */
@RestController
@RequestMapping("/api/emotion-diary")
public class EmotionDiaryController {

    @Resource
    private EmotionDiaryService emotionDiaryService;

    // ---------------- 后台 ----------------

    @GetMapping("/admin/page")
    public Result<Page<EmotionDiaryPageItemResponseDTO>> adminPage(
            @RequestParam(defaultValue = "1") long currentPage,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String moodScoreRange) {
        JwtTokenUtil.requireAdmin();
        return Result.success(emotionDiaryService.adminPage(currentPage, size, userId, moodScoreRange));
    }

    @DeleteMapping("/admin/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        JwtTokenUtil.requireAdmin();
        emotionDiaryService.delete(id);
        return Result.success();
    }

    // ---------------- 用户端 ----------------

    /**
     * 新增（或覆盖）今天的记录
     * overwrite=true 时，如果今天已记录则直接更新
     */
    @PostMapping
    public Result<Map<String, Long>> create(@Valid @RequestBody EmotionDiaryCreateCommandDTO command,
                                            @RequestParam(defaultValue = "false") boolean overwrite) {
        Long userId = JwtTokenUtil.getCurrentUserId();
        Long id = emotionDiaryService.create(userId, command, overwrite);
        return Result.success(Map.of("id", id));
    }

    @GetMapping("/my")
    public Result<List<EmotionDiary>> myDiaries() {
        Long userId = JwtTokenUtil.getCurrentUserId();
        return Result.success(emotionDiaryService.myDiaries(userId));
    }

    @GetMapping("/overview")
    public Result<EmotionOverviewDTO> overview(@RequestParam(defaultValue = "14") int days) {
        Long userId = JwtTokenUtil.getCurrentUserId();
        return Result.success(emotionDiaryService.overview(userId, days));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteMy(@PathVariable Long id) {
        emotionDiaryService.deleteMy(id, JwtTokenUtil.getCurrentUserId());
        return Result.success();
    }

    /** 重新生成某条记录的 AI 洞察 */
    @PostMapping("/{id}/analyze")
    public Result<Map<String, String>> reAnalyze(@PathVariable Long id) {
        String json = emotionDiaryService.reAnalyze(id, JwtTokenUtil.getCurrentUserId());
        return Result.success(Map.of("aiEmotionAnalysis", json));
    }
}
