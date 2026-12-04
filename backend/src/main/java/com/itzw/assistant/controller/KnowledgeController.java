package com.itzw.assistant.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itzw.assistant.DTO.command.ArticleCreateUpdateCommandDTO;
import com.itzw.assistant.DTO.response.ArticleDetailResponseDTO;
import com.itzw.assistant.DTO.response.ArticlePageItemResponseDTO;
import com.itzw.assistant.common.Result;
import com.itzw.assistant.entity.KnowledgeCategory;
import com.itzw.assistant.service.KnowledgeService;
import com.itzw.assistant.util.JwtTokenUtil;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识模块接口（后台"知识文章"页 + 前端"知识库"页共用）
 * 前缀 /api/knowledge，与前端 admin.js 里的路径完全一致
 */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    @Resource
    private KnowledgeService knowledgeService;

    // 分类树
    @GetMapping("/category/tree")
    public Result<List<KnowledgeCategory>> categoryTree() {
        return Result.success(knowledgeService.categoryTree());
    }

    // 文章分页
    @GetMapping("/article/page")
    public Result<Page<ArticlePageItemResponseDTO>> articlePage(
            @RequestParam(defaultValue = "1") long currentPage,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Long category,
            @RequestParam(required = false) Integer status) {
        return Result.success(knowledgeService.pageArticle(currentPage, size, title, category, status));
    }

    // 文章详情
    @GetMapping("/article/{id}")
    public Result<ArticleDetailResponseDTO> articleDetail(@PathVariable Long id) {
        return Result.success(knowledgeService.getArticleDetail(id));
    }

    // 新增文章（作者取当前登录用户）
    @PostMapping("/article")
    public Result<Void> createArticle(@Valid @RequestBody ArticleCreateUpdateCommandDTO command) {
        JwtTokenUtil.requireAdmin();
        Long userId = JwtTokenUtil.getCurrentUserId();
        knowledgeService.createArticle(userId, command);
        return Result.success();
    }

    // 更新文章
    @PutMapping("/article/{id}")
    public Result<Void> updateArticle(@PathVariable Long id, @Valid @RequestBody ArticleCreateUpdateCommandDTO command) {
        JwtTokenUtil.requireAdmin();
        knowledgeService.updateArticle(id, command);
        return Result.success();
    }

    // 改文章状态（发布/下线）
    @PutMapping("/article/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        JwtTokenUtil.requireAdmin();
        knowledgeService.changeArticleStatus(id, body.get("status"));
        return Result.success();
    }

    // 删除文章
    @DeleteMapping("/article/{id}")
    public Result<Void> deleteArticle(@PathVariable Long id) {
        JwtTokenUtil.requireAdmin();
        knowledgeService.deleteArticle(id);
        return Result.success();
    }
}
