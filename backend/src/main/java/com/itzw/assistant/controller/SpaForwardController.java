package com.itzw.assistant.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 前端 SPA（Vue Router history 模式）回退转发。
 *
 * 生产环境把前端构建产物（dist）放进 classpath:/static 后，
 * 刷新 /knowledge、/back/dashboard 这类前端路由时，
 * Spring 找不到对应资源会 404，这里统一转发回 index.html，
 * 由前端路由接管渲染。
 *
 * 注意：不要加 /api/** 和 /uploads/**，接口与上传文件必须走真实处理。
 */
@Controller
public class SpaForwardController {

    @GetMapping({
            "/",
            "/knowledge",
            "/knowledge/**",
            "/consultation/**",
            "/emotion-diary",
            "/profile",
            "/auth/**",
            "/back/**"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
