package com.itzw.assistant.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 统一响应结构 Result 的单元测试。
 * 纯 POJO 测试，不启动 Spring 容器、不依赖数据库。
 */
class ResultTest {

    @Test
    @DisplayName("success() 无参：返回成功码与成功消息，data 为 null")
    void successWithoutData() {
        Result<String> result = Result.success();

        assertEquals("200", result.getCode());
        assertEquals("操作成功", result.getMsg());
        assertNull(result.getData());
    }

    @Test
    @DisplayName("success(data)：成功响应携带数据")
    void successWithData() {
        Result<String> result = Result.success("hello");

        assertEquals("200", result.getCode());
        assertEquals("hello", result.getData());
    }

    @Test
    @DisplayName("error()：返回通用失败码")
    void errorDefault() {
        Result<Void> result = Result.error();

        assertEquals("-1", result.getCode());
        assertEquals("操作失败", result.getMsg());
    }

    @Test
    @DisplayName("error(code,msg,data)：自定义错误码、消息与数据")
    void errorCustom() {
        Result<String> result = Result.error("4002", "参数格式不正确", "detail");

        assertEquals("4002", result.getCode());
        assertEquals("参数格式不正确", result.getMsg());
        assertEquals("detail", result.getData());
    }
}
