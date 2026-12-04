package com.itzw.assistant.heartbeat;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 页面心跳接口：前端页面每隔一段时间上报一次在线状态。
 * HeartbeatAutoShutdown 据此判断「是否还有页面开着」——
 * 所有页面关闭（心跳停止超过阈值）后自动停止服务，
 * 配合一键启动脚本实现「双击启动、关页面即停」的使用方式。
 */
@RestController
@RequestMapping("/api")
public class HeartbeatController {

    /**
     * 最近一次心跳时间（毫秒时间戳）。
     * 启动时初始化为当前时间，给浏览器打开页面留出缓冲；
     * 初始值也意味着：启动脚本若没能打开浏览器，服务会在超时后自动退出，不会空转。
     */
    public static final AtomicLong LAST_HEARTBEAT = new AtomicLong(System.currentTimeMillis());

    @PostMapping("/heartbeat")
    public Map<String, Object> heartbeat() {
        LAST_HEARTBEAT.set(System.currentTimeMillis());
        return Map.of("code", "200", "msg", "ok");
    }
}
