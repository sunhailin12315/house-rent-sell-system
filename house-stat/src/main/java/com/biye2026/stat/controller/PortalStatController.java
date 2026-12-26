package com.biye2026.stat.controller;

import com.biye2026.common.core.domain.Result;
import com.biye2026.stat.domain.vo.PortalStatVo;
import com.biye2026.stat.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端门户统计控制器（公开只读接口，SecurityConfig 已对 /portal/stats 放行）。
 */
@RestController
@RequestMapping("/portal/stats")
public class PortalStatController {

    @Autowired
    private StatService statService;

    /** 首页数据条：在售/在租/小区数/累计成交 */
    @GetMapping
    public Result<PortalStatVo> overview() {
        return Result.success(statService.portalOverview());
    }
}