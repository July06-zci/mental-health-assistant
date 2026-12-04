package com.itzw.assistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itzw.assistant.DTO.command.ArticleCreateUpdateCommandDTO;
import com.itzw.assistant.DTO.response.ArticleDetailResponseDTO;
import com.itzw.assistant.DTO.response.ArticlePageItemResponseDTO;
import com.itzw.assistant.entity.KnowledgeArticle;
import com.itzw.assistant.entity.KnowledgeCategory;
import com.itzw.assistant.entity.User;
import com.itzw.assistant.exception.BusinessException;
import com.itzw.assistant.mapper.KnowledgeArticleMapper;
import com.itzw.assistant.mapper.KnowledgeCategoryMapper;
import com.itzw.assistant.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 知识模块服务：分类 + 文章
 */
@Service
public class KnowledgeService {

    @Resource
    private KnowledgeCategoryMapper categoryMapper;

    @Resource
    private KnowledgeArticleMapper articleMapper;

    @Resource
    private UserMapper userMapper;

    // ---------------- 分类 ----------------

    public List<KnowledgeCategory> categoryTree() {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<KnowledgeCategory>()
                        .orderByAsc(KnowledgeCategory::getSortOrder)
        );
    }

    // ---------------- 文章 ----------------

    public Page<ArticlePageItemResponseDTO> pageArticle(long current, long size, String title, Long category, Integer status) {
        // 1. 先查符合条件的总数（给前端分页条 total 用）
        LambdaQueryWrapper<KnowledgeArticle> countWrapper = new LambdaQueryWrapper<>();
        countWrapper.like(StringUtils.hasText(title), KnowledgeArticle::getTitle, title)
                    .eq(category != null, KnowledgeArticle::getCategoryId, category)
                    .eq(status != null, KnowledgeArticle::getStatus, status);
        long total = articleMapper.selectCount(countWrapper);

        Page<ArticlePageItemResponseDTO> resultPage = new Page<>(current, size, total);
        if (total == 0) {
            resultPage.setRecords(java.util.Collections.emptyList());
            return resultPage;
        }

        // 2. 手写 LIMIT 分页（不依赖分页拦截器，避免额外引入 jsqlparser 依赖）
        long offset = (current - 1) * size;
        LambdaQueryWrapper<KnowledgeArticle> pageWrapper = new LambdaQueryWrapper<>();
        pageWrapper.like(StringUtils.hasText(title), KnowledgeArticle::getTitle, title)
                   .eq(category != null, KnowledgeArticle::getCategoryId, category)
                   .eq(status != null, KnowledgeArticle::getStatus, status)
                   .orderByDesc(KnowledgeArticle::getUpdatedAt)
                   .last("limit " + offset + ", " + size);

        List<KnowledgeArticle> articleList = articleMapper.selectList(pageWrapper);

        // 3. 转成前端需要的结构
        List<ArticlePageItemResponseDTO> records = articleList.stream().map(a -> {
            ArticlePageItemResponseDTO dto = new ArticlePageItemResponseDTO();
            dto.setId(a.getId());
            dto.setTitle(a.getTitle());
            dto.setCategory(a.getCategoryId());       // 前端 categoryMap 的 key
            dto.setAuthorName(a.getAuthorName());
            dto.setReadCount(a.getReadCount());
            dto.setUpdatedAt(a.getUpdatedAt());
            dto.setStatus(a.getStatus());
            dto.setSummary(a.getSummary());
            dto.setCoverImage(a.getCoverImage());
            dto.setTags(a.getTags());
            return dto;
        }).collect(Collectors.toList());

        resultPage.setRecords(records);
        return resultPage;
    }

    public ArticleDetailResponseDTO getArticleDetail(Long id) {
        KnowledgeArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        // 阅读量 +1：数据库原子自增，避免并发覆盖
        articleMapper.update(null, new LambdaUpdateWrapper<KnowledgeArticle>()
                .eq(KnowledgeArticle::getId, id)
                .setSql("read_count = IFNULL(read_count, 0) + 1"));
        article.setReadCount((article.getReadCount() == null ? 0 : article.getReadCount()) + 1);
        ArticleDetailResponseDTO dto = new ArticleDetailResponseDTO();
        dto.setId(article.getId());
        dto.setTitle(article.getTitle());
        dto.setCategoryId(article.getCategoryId());
        dto.setSummary(article.getSummary());
        dto.setContent(article.getContent());
        dto.setCoverImage(article.getCoverImage());
        dto.setTags(article.getTags());
        dto.setStatus(article.getStatus());
        dto.setReadCount(article.getReadCount());
        dto.setAuthorName(article.getAuthorName());
        dto.setCreatedAt(article.getCreatedAt());
        dto.setUpdatedAt(article.getUpdatedAt());

        // 顺便带出分类名
        if (article.getCategoryId() != null) {
            KnowledgeCategory category = categoryMapper.selectById(article.getCategoryId());
            dto.setCategoryName(category != null ? category.getCategoryName() : null);
        }
        return dto;
    }

    public void createArticle(Long userId, ArticleCreateUpdateCommandDTO command) {
        // 取当前用户作为作者
        User author = userMapper.selectById(userId);
        if (author == null) {
            throw new BusinessException("用户不存在");
        }

        KnowledgeArticle article = KnowledgeArticle.builder()
                .categoryId(command.getCategoryId())
                .title(command.getTitle())
                .summary(command.getSummary())
                .content(command.getContent())
                .coverImage(command.getCoverImage())
                .tags(command.getTags())
                .status(command.getStatus() == null ? 0 : command.getStatus())
                .readCount(0)
                .authorId(author.getId())
                .authorName(author.getDisplayName())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        articleMapper.insert(article);
    }

    public void updateArticle(Long id, ArticleCreateUpdateCommandDTO command) {
        KnowledgeArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        article.setCategoryId(command.getCategoryId());
        article.setTitle(command.getTitle());
        article.setSummary(command.getSummary());
        article.setContent(command.getContent());
        article.setCoverImage(command.getCoverImage());
        article.setTags(command.getTags());
        if (command.getStatus() != null) {
            article.setStatus(command.getStatus());
        }
        article.setUpdatedAt(LocalDateTime.now());
        articleMapper.updateById(article);
    }

    public void changeArticleStatus(Long id, Integer status) {
        KnowledgeArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        article.setStatus(status);
        article.setUpdatedAt(LocalDateTime.now());
        articleMapper.updateById(article);
    }

    public void deleteArticle(Long id) {
        articleMapper.deleteById(id);
    }
}
