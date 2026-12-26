package com.biye2026.stat.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.stat.domain.dto.CommunityStatExcel;
import com.biye2026.stat.domain.vo.CommunityStatVo;
import com.biye2026.stat.domain.vo.StatOverviewVo;
import com.biye2026.stat.domain.vo.StatTrendVo;
import com.biye2026.stat.service.StatService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 统计报表控制器（仪表盘）：总览、月度趋势、小区统计、导出。
 */
@RestController
@RequestMapping("/stat/dashboard")
public class StatController {

    @Autowired
    private StatService statService;

    @GetMapping("/overview")
    @PreAuthorize("@ss.hasPermi('stat:dashboard:view')")
    public Result<StatOverviewVo> overview() {
        return Result.success(statService.overview());
    }

    @GetMapping("/trend")
    @PreAuthorize("@ss.hasPermi('stat:dashboard:query')")
    public Result<List<StatTrendVo>> trend(@RequestParam(defaultValue = "6") Integer months) {
        return Result.success(statService.trend(months));
    }

    @GetMapping("/community")
    @PreAuthorize("@ss.hasPermi('stat:dashboard:query')")
    public Result<List<CommunityStatVo>> community() {
        return Result.success(statService.communityStats());
    }

    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('stat:dashboard:export')")
    @Log(title = "统计报表", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response) throws IOException {
        List<CommunityStatVo> stats = statService.communityStats();
        if (stats.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        List<CommunityStatExcel> rows = new ArrayList<>();
        for (CommunityStatVo s : stats) {
            CommunityStatExcel e = new CommunityStatExcel();
            e.setCommunityName(s.getCommunityName());
            e.setLeaseCount(s.getLeaseCount());
            e.setSellCount(s.getSellCount());
            rows.add(e);
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("小区房源统计", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        EasyExcel.write(response.getOutputStream(), CommunityStatExcel.class).sheet("小区房源统计").doWrite(rows);
    }
}