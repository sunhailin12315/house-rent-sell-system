package com.biye2026.order.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.order.domain.HouseLeaseOrder;
import com.biye2026.order.domain.dto.HouseLeaseOrderQuery;
import com.biye2026.order.domain.dto.LeaseOrderCreateDto;
import com.biye2026.order.domain.dto.LeaseOrderExcel;
import com.biye2026.order.domain.dto.OrderAuditBody;
import com.biye2026.order.service.HouseLeaseOrderService;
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
 * 租房订单控制器。
 * 取消接口不设权限注解（任何登录用户可取消本人订单，服务层校验归属）；
 * 审核/完成走 order:lease:audit，支付走 order:lease:pay（会员菜单均有）。
 */
@RestController
@RequestMapping("/order/lease")
public class HouseLeaseOrderController {

    @Autowired
    private HouseLeaseOrderService orderService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('order:lease:list')")
    public Result<PageResult<HouseLeaseOrder>> list(HouseLeaseOrderQuery query) {
        IPage<HouseLeaseOrder> page = orderService.selectOrderPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('order:lease:query')")
    public Result<HouseLeaseOrder> get(@PathVariable Long id) {
        return Result.success(orderService.selectOrderById(id));
    }

    /** 下单（会员） */
    @PostMapping
    @PreAuthorize("@ss.hasPermi('order:lease:add')")
    @Log(title = "租房订单", businessType = BusinessType.INSERT)
    public Result<HouseLeaseOrder> add(@Valid @RequestBody LeaseOrderCreateDto dto) {
        return Result.success(orderService.createOrder(dto));
    }

    /** 审核（经纪人/管理员） */
    @PutMapping("/audit")
    @PreAuthorize("@ss.hasPermi('order:lease:audit')")
    @Log(title = "租房订单", businessType = BusinessType.AUDIT)
    public Result<Void> audit(@Valid @RequestBody OrderAuditBody body) {
        orderService.auditOrder(body.getId(), body.getPass(), body.getAuditRemark());
        return Result.success();
    }

    /** 支付（模拟，会员本人） */
    @PutMapping("/pay/{id}")
    @PreAuthorize("@ss.hasPermi('order:lease:pay')")
    @Log(title = "租房订单", businessType = BusinessType.PAY)
    public Result<Void> pay(@PathVariable Long id) {
        orderService.payOrder(id);
        return Result.success();
    }

    /** 取消（本人，服务层校验归属） */
    @PutMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        orderService.cancelOrder(id);
        return Result.success();
    }

    /** 完成（经纪人/管理员） */
    @PutMapping("/complete/{id}")
    @PreAuthorize("@ss.hasPermi('order:lease:audit')")
    @Log(title = "租房订单", businessType = BusinessType.UPDATE)
    public Result<Void> complete(@PathVariable Long id) {
        orderService.completeOrder(id);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('order:lease:remove')")
    @Log(title = "租房订单", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        orderService.deleteOrderByIds(ids);
        return Result.success();
    }

    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('order:lease:export')")
    @Log(title = "租房订单", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response, HouseLeaseOrderQuery query) throws IOException {
        List<LeaseOrderExcel> list = orderService.exportList(query);
        if (list.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode("租房订单", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        EasyExcel.write(response.getOutputStream(), LeaseOrderExcel.class).sheet("租房订单").doWrite(list);
    }
}