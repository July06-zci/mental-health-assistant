package com.itzw.assistant.DTO.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文章详情（编辑弹窗回显用）
 */
@Data
public class ArticleDetailResponseDTO {
    private Long id;
    private String title;
    private Long categoryId;
    private String categoryName;
    private String summary;
    private String content;
    private String coverImage;
    private String tags;
    private Integer status;
    private Integer readCount;
    private String authorName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
