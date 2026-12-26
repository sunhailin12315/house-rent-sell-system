package com.biye2026.system.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.system.domain.SysOperLog;
import com.biye2026.system.domain.dto.SysOperLogExcel;
import com.biye2026.system.domain.dto.SysOperLogQuery;
import com.biye2026.system.service.SysOperLogService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 操作日志控制器：分页查询、删除、清空、导出。
 */
@RestController
@RequestMapping("/system/operlog")
public class SysOperlogController {

    @Autowired
    private SysOperLogService operLogService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('system:operlog:list')")
    public Result<PageResult<SysOperLog>> list(SysOperLogQuery query) {
        IPage<SysOperLog> page = operLogService.selectOperLogPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('system:operlog:remove')")
    @Log(title = "操作日志", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        operLogService.deleteOperLogByIds(ids);
        return Result.success();
    }

    /** 清空超过指定天数的日志（默认 30 天） */
    @DeleteMapping("/clean")
    @PreAuthorize("@ss.hasPermi('system:operlog:remove')")
    @Log(title = "操作日志", businessType = BusinessType.DELETE)
    public Result<Void> clean() {
        operLogService.cleanOperLog(30);
        return Result.success();
    }

    /** Excel 导出（按查询条件） */
    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('system:operlog:export')")
    @Log(title = "操作日志", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response, SysOperLogQuery query) throws IOException {
        List<SysOperLogExcel> list = operLogService.exportList(query);
        if (list.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("操作日志", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        EasyExcel.write(response.getOutputStream(), SysOperLogExcel.class).sheet("操作日志").doWrite(list);
    }
}