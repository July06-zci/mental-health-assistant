package com.itzw.assistant.controller;

import cn.hutool.json.JSONUtil;
import com.itzw.assistant.AIService.PsychologicalSupportService;
import com.itzw.assistant.AIService.StructOutput;
import com.itzw.assistant.DTO.command.ConsultationSessionCreateDTO;
import com.itzw.assistant.DTO.command.ConsultationStreamDTO;
import com.itzw.assistant.common.Result;
import com.itzw.assistant.common.ResultCode;
import com.itzw.assistant.exception.BusinessException;
import com.itzw.assistant.util.JwtTokenUtil;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/psychological-chat")
public class PsychologicalChatController {

    private static final Logger log = LoggerFactory.getLogger(PsychologicalChatController.class);

    @Autowired
    private PsychologicalSupportService psychologicalSupportService;

    /**
     * 开启会话：会同步生成 AI 的开场回应并落库
     */
    @PostMapping("/session/start")
    public Result<StructOutput.StreamChatSession> startSession(@Valid @RequestBody ConsultationSessionCreateDTO createDTO) {
        Long userId = JwtTokenUtil.getCurrentUserId();
        StructOutput.StreamChatSession session = psychologicalSupportService.startSession(userId, createDTO);
        return Result.success(session);
    }

    /**
     * 流式对话（SSE）
     * event: message -> {"content":"一段增量文本"}
     * event: done    -> {}   一轮结束
     * event: error   -> {"code":"...","msg":"..."} 出错（前端据此显示提示）
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> streamChat(@Valid @RequestBody ConsultationStreamDTO streamDTO) {
        Long userId;
        try {
            userId = JwtTokenUtil.getCurrentUserId();
        } catch (Exception e) {
            return Flux.just(errorEvent(ResultCode.ACCESS_UNAUTHORIZED.getCode(),
                    ResultCode.ACCESS_UNAUTHORIZED.getMsg()));
        }
        if (userId == null) {
            return Flux.just(errorEvent(ResultCode.ACCESS_UNAUTHORIZED.getCode(), "用户未登录"));
        }

        final Long currentUserId = userId;

        return psychologicalSupportService
                .streamPsychologicalChat(streamDTO.getSessionId(), streamDTO.getUserMessage(), currentUserId)
                // 前端用"event: message"+"data"，这里保持简单：一个事件一段文本
                .map(fragment -> ServerSentEvent.<String>builder()
                        .event("message")
                        .data(JSONUtil.toJsonStr(Map.of("code", "200", "content", fragment)))
                        .build())
                .concatWith(Flux.just(ServerSentEvent.<String>builder()
                        .event("done")
                        .data("{}")
                        .build()))
                .onErrorResume(err -> {
                    log.warn("流式对话失败", err);
                    String msg = err instanceof BusinessException be ? be.getMessage() : "AI 服务暂时不可用，请稍后再试";
                    return Flux.just(errorEvent(ResultCode.SYSTEM_ERROR.getCode(), msg),
                            ServerSentEvent.<String>builder().event("done").data("{}").build());
                });
    }

    private ServerSentEvent<String> errorEvent(String code, String msg) {
        Map<String, Object> body = new HashMap<>();
        body.put("code", code);
        body.put("msg", msg);
        return ServerSentEvent.<String>builder()
                .event("error")
                .data(JSONUtil.toJsonStr(body))
                .build();
    }
}
