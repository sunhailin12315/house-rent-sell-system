package com.biye2026.order.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.order.domain.HouseSellOrder;
import com.biye2026.order.domain.dto.HouseSellOrderQuery;
import com.biye2026.order.domain.dto.OrderAuditBody;
import com.biye2026.order.domain.dto.SellOrderCreateDto;
import com.biye2026.order.domain.dto.SellOrderExcel;
import com.biye2026.order.service.HouseSellOrderService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 售房订单控制器（权限/动作同租房订单，前缀 order:sell）。
 */
@RestController
@RequestMapping("/order/sell")
public class HouseSellOrderController {

    @Autowired
    private HouseSellOrderService orderService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('order:sell:list')")
    public Result<PageResult<HouseSellOrder>> list(HouseSellOrderQuery query) {
        IPage<HouseSellOrder> page = orderService.selectOrderPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('order:sell:query')")
    public Result<HouseSellOrder> get(@PathVariable Long id) {
        return Result.success(orderService.selectOrderById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('order:sell:add')")
    @Log(title = "售房订单", businessType = BusinessType.INSERT)
    public Result<HouseSellOrder> add(@Valid @RequestBody SellOrderCreateDto dto) {
        return Result.success(orderService.createOrder(dto));
    }

    @PutMapping("/audit")
    @PreAuthorize("@ss.hasPermi('order:sell:audit')")
    @Log(title = "售房订单", businessType = BusinessType.AUDIT)
    public Result<Void> audit(@Valid @RequestBody OrderAuditBody body) {
        orderService.auditOrder(body.getId(), body.getPass(), body.getAuditRemark());
        return Result.success();
    }

    @PutMapping("/pay/{id}")
    @PreAuthorize("@ss.hasPermi('order:sell:pay')")
    @Log(title = "售房订单", businessType = BusinessType.PAY)
    public Result<Void> pay(@PathVariable Long id) {
        orderService.payOrder(id);
        return Result.success();
    }

    @PutMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancelOrder(id);
        return Result.success();
    }

    @PutMapping("/complete/{id}")
    @PreAuthorize("@ss.hasPermi('order:sell:audit')")
    @Log(title = "售房订单", businessType = BusinessType.UPDATE)
    public Result<Void> complete(@PathVariable Long id) {
        orderService.completeOrder(id);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('order:sell:remove')")
    @Log(title = "售房订单", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        orderService.deleteOrderByIds(ids);
        return Result.success();
    }

    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('order:sell:export')")
    @Log(title = "售房订单", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response, HouseSellOrderQuery query) throws IOException {
        List<SellOrderExcel> list = orderService.exportList(query);
        if (list.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("售房订单", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        EasyExcel.write(response.getOutputStream(), SellOrderExcel.class).sheet("售房订单").doWrite(list);
    }
}