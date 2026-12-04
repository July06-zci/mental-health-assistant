package com.itzw.assistant.DTO.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文章分页列表项
 * 注意：前端 knowledge.vue 里用 categoryMap[scope.row.category] 做分类名映射，
 * 所以这里必须返回一个名为 category 的字段，且值为分类ID。
 */
@Data
public class ArticlePageItemResponseDTO {
    private Long id;
    private String title;
    private Long category;      // 分类ID（前端用它查分类名）
    private String categoryName;
    private String authorName;
    private Integer readCount;
    private LocalDateTime updatedAt;
    private Integer status;
    /** 摘要：后台列表和前台卡片都用它做副标题 */
    private String summary;
    /** 封面图相对路径 */
    private String coverImage;
    /** 标签，逗号分隔 */
    private String tags;
}
