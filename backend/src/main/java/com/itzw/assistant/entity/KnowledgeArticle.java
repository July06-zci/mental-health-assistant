package com.itzw.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识文章实体
 */
@Data
@Builder
@TableName("knowledge_article")
public class KnowledgeArticle {

    @TableId(type = IdType.AUTO)
    private Long id;

    // 分类ID
    @TableField("category_id")
    private Long categoryId;

    // 文章标题
    @TableField("title")
    private String title;

    // 摘要
    @TableField("summary")
    private String summary;

    // 富文本内容(HTML)
    @TableField("content")
    private String content;

    // 封面图路径
    @TableField("cover_image")
    private String coverImage;

    // 标签(逗号分隔)
    @TableField("tags")
    private String tags;

    // 状态 0草稿 1已发布 2已下线
    @TableField("status")
    private Integer status;

    // 阅读量
    @TableField("read_count")
    private Integer readCount;

    // 作者ID
    @TableField("author_id")
    private Long authorId;

    // 作者名(冗余，避免列表每次都连表查用户)
    @TableField("author_name")
    private String authorName;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
