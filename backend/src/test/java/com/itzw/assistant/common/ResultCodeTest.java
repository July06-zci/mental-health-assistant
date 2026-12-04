package com.itzw.assistant.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 响应码枚举的一致性测试。
 * 前端响应拦截器依赖特定错误码判断跳转（如 A0301 / A0230），
 * 这里用测试锁定这些约定，防止后人误改导致前后端失配。
 */
class ResultCodeTest {

    @Test
    @DisplayName("成功与通用失败的码值固定")
    void basicCodes() {
        assertEquals("200", ResultCode.SUCCESS.getCode());
        assertEquals("-1", ResultCode.ERROR.getCode());
        assertEquals("500", ResultCode.SYSTEM_ERROR.getCode());
    }

    @Test
    @DisplayName("token 相关错误码与前端约定一致")
    void tokenCodes() {
        // 前端 utils/request.js 的响应拦截器按这些码跳转登录
        assertEquals("A0230", ResultCode.TOKEN_INVALID.getCode());
        assertEquals("A0230", ResultCode.TOKEN_EXPIRED.getCode());
        assertEquals("A0301", ResultCode.ACCESS_UNAUTHORIZED.getCode());
    }

    @Test
    @DisplayName("每个枚举项都有非空的码与消息")
    void allCodesHaveMessage() {
        for (ResultCode code : ResultCode.values()) {
            assertNotNull(code.getCode(), code.name() + " 的 code 不应为空");
            assertFalse(code.getCode().isBlank(), code.name() + " 的 code 不应为空白");
            assertNotNull(code.getMsg(), code.name() + " 的 msg 不应为空");
            assertFalse(code.getMsg().isBlank(), code.name() + " 的 msg 不应为空白");
        }
    }
}
