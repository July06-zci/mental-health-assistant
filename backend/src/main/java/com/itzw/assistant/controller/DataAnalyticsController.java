package com.itzw.assistant.controller;

import com.itzw.assistant.DTO.response.DataAnalyticsOverviewDTO;
import com.itzw.assistant.common.Result;
import com.itzw.assistant.service.DataAnalyticsService;
import com.itzw.assistant.util.JwtTokenUtil;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 数据分析界面（仅管理员可访问）

@RestController
@RequestMapping("/api/data-analytics")
public class DataAnalyticsController {

    @Resource
    private DataAnalyticsService dataAnalyticsService;

    @GetMapping("/overview")
    public Result<DataAnalyticsOverviewDTO> overview() {
        JwtTokenUtil.requireAdmin();
        return Result.success(dataAnalyticsService.getOverview());
    }
}
