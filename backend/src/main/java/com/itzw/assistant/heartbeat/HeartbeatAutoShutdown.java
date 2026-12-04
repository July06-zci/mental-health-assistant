package com.itzw.assistant.heartbeat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 自动停机监控：只要没有任何浏览器页面打开（心跳停止超过阈值），
 * 就认为用户已经用完项目，自动退出进程，省去手动停止的麻烦。
 *
 * 可通过配置调整：
 *   auto-shutdown.enabled    是否启用（IDEA 里开发调试时可设为 false）
 *   auto-shutdown.timeout-ms 无心跳多久后停止（默认 90 秒）
 */
@Component
public class HeartbeatAutoShutdown {

    private static final Logger log = LoggerFactory.getLogger(HeartbeatAutoShutdown.class);

    private final boolean enabled;
    private final long timeoutMs;

    public HeartbeatAutoShutdown(
            @Value("${auto-shutdown.enabled:true}") boolean enabled,
            @Value("${auto-shutdown.timeout-ms:90000}") long timeoutMs) {
        this.enabled = enabled;
        this.timeoutMs = timeoutMs;
        if (enabled) {
            log.info("自动停机已开启：页面全部关闭且超过 {} 秒无访问后，服务将自动停止", timeoutMs / 1000);
        }
    }

    /** 每 15 秒检查一次；启动后先等 15 秒再开始，避免刚启动就被误判 */
    @Scheduled(fixedDelay = 15_000, initialDelay = 15_000)
    public void check() {
        if (!enabled) {
            return;
        }
        long idleMs = System.currentTimeMillis() - HeartbeatController.LAST_HEARTBEAT.get();
        if (idleMs > timeoutMs) {
            log.info("检测到所有页面已关闭（已 {} 秒无访问），服务自动停止。下次使用请双击「启动心屿.bat」", idleMs / 1000);
            // 单独线程退出，避免阻塞调度线程导致 Spring 无法完成优雅关闭
            new Thread(() -> System.exit(0), "auto-shutdown").start();
        }
    }
}
