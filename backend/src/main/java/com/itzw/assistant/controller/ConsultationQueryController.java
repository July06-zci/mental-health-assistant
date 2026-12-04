package com.itzw.assistant.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itzw.assistant.DTO.response.ConsultationMessageResponseDTO;
import com.itzw.assistant.DTO.response.ConsultationSessionPageItemResponseDTO;
import com.itzw.assistant.common.Result;
import com.itzw.assistant.exception.BusinessException;
import com.itzw.assistant.service.ConsultationQueryService;
import com.itzw.assistant.util.JwtTokenUtil;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 咨询记录查询接口
 *  - /api/psychological-chat/sessions           后台分页（全部用户）
 *  - /api/psychological-chat/sessions/{id}/messages 后台明细
 *  - /api/psychological-chat/my-sessions        用户端：我的历史会话
 *  - /api/psychological-chat/sessions/{id}      用户端：删除自己的会话
 */
@RestController
@RequestMapping("/api/psychological-chat")
public class ConsultationQueryController {

    @Resource
    private ConsultationQueryService consultationQueryService;

    // 会话列表（分页，后台）
    @GetMapping("/sessions")
    public Result<Page<ConsultationSessionPageItemResponseDTO>> sessions(
            @RequestParam(defaultValue = "1") long currentPage,
            @RequestParam(defaultValue = "10") long size) {
        JwtTokenUtil.requireAdmin();
        return Result.success(consultationQueryService.pageSessions(currentPage, size));
    }

    // 我的会话列表（用户端侧边栏）
    @GetMapping("/my-sessions")
    public Result<List<ConsultationSessionPageItemResponseDTO>> mySessions(
            @RequestParam(defaultValue = "50") int limit) {
        Long userId = JwtTokenUtil.getCurrentUserId();
        return Result.success(consultationQueryService.mySessions(userId, limit));
    }

    // 会话消息明细（后台可看全部，用户端只能看自己的）
    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<ConsultationMessageResponseDTO>> messages(
            @PathVariable String sessionId,
            @RequestParam(defaultValue = "false") boolean admin) {
        // 只有管理员才能用 admin=true 绕过归属校验
        if (admin) {
            JwtTokenUtil.requireAdmin();
        }
        Long userId = admin ? null : JwtTokenUtil.getCurrentUserId();
        return Result.success(consultationQueryService.sessionMessages(parseSessionId(sessionId), userId));
    }

    // 删除会话（本人或管理员）
    @DeleteMapping("/sessions/{sessionId}")
    public Result<Void> deleteSession(@PathVariable String sessionId) {
        Integer roleType = JwtTokenUtil.getCurrentRoleType();
        Long userId = (roleType != null && roleType == 2) ? null : JwtTokenUtil.getCurrentUserId();
        consultationQueryService.deleteSession(parseSessionId(sessionId), userId);
        return Result.success();
    }

    /**
     * 会话标识统一支持两种写法：
     *  - 纯数字 12
     *  - 带前缀 session_12（与 /session/start、/stream 接口返回的 sessionId 保持一致）
     */
    private Long parseSessionId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("会话标识不能为空");
        }
        String value = raw.trim();
        if (value.startsWith("session_")) {
            value = value.substring("session_".length());
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new BusinessException("会话标识格式不正确：" + raw);
        }
    }
}
