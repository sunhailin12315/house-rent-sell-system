package com.biye2026.order.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.order.domain.PayRecord;
import com.biye2026.order.domain.dto.PayRecordExcel;
import com.biye2026.order.domain.dto.PayRecordQuery;
import com.biye2026.order.service.PayRecordService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 支付流水控制器（查询/导出；流水由支付流程写入）。
 */
@RestController
@RequestMapping("/order/pay")
public class PayRecordController {

    @Autowired
    private PayRecordService payRecordService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('order:pay:list')")
    public Result<PageResult<PayRecord>> list(PayRecordQuery query) {
        IPage<PayRecord> page = payRecordService.selectPayPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('order:pay:query')")
    public Result<PayRecord> get(@PathVariable Long id) {
        return Result.success(payRecordService.getById(id));
    }

    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('order:pay:export')")
    @Log(title = "支付流水", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response, PayRecordQuery query) throws IOException {
        List<PayRecordExcel> list = payRecordService.exportList(query);
        if (list.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("支付流水", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        EasyExcel.write(response.getOutputStream(), PayRecordExcel.class).sheet("支付流水").doWrite(list);
    }
}