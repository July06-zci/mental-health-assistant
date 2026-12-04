package com.itzw.assistant.DTO.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增/更新文章的命令对象
 * 字段与前端 ArticleDialog.vue 提交的 body 一一对应
 */
@Data
public class ArticleCreateUpdateCommandDTO {

    private Long id;

    @NotBlank(message = "文章标题不能为空")
    @Size(max = 200, message = "文章标题最长200个字符")
    private String title;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    @Size(max = 1000, message = "摘要最长1000个字符")
    private String summary;

    private String content;   // 富文本HTML

    private String coverImage;

    private String tags;      // 逗号分隔

    private Integer status;   // 0草稿 1发布 2下线，为空时默认0
}
