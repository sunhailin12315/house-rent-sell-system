package com.biye2026.order.controller;

import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.order.domain.Appointment;
import com.biye2026.order.domain.dto.AppointmentCreateDto;
import com.biye2026.order.domain.dto.AppointmentProcessBody;
import com.biye2026.order.domain.dto.AppointmentQuery;
import com.biye2026.order.service.AppointmentService;
import com.baomidou.mybatisplus.core.metadata.IPage;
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

/**
 * 预约看房控制器（差异化功能）：会员预约、经纪人处理、本人取消。
 */
@RestController
@RequestMapping("/order/appointment")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('order:appointment:list')")
    public Result<PageResult<Appointment>> list(AppointmentQuery query) {
        IPage<Appointment> page = appointmentService.selectAppointmentPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('order:appointment:query')")
    public Result<Appointment> get(@PathVariable Long id) {
        return Result.success(appointmentService.selectByIdScoped(id));
    }

    /** 会员预约看房 */
    @PostMapping
    @PreAuthorize("@ss.hasPermi('order:appointment:add')")
    @Log(title = "预约看房", businessType = BusinessType.INSERT)
    public Result<Appointment> add(@Valid @RequestBody AppointmentCreateDto dto) {
        return Result.success(appointmentService.createAppointment(dto));
    }

    /** 经纪人/管理员处理（确认/完成/取消） */
    @PutMapping("/process")
    @PreAuthorize("@ss.hasPermi('order:appointment:process')")
    @Log(title = "预约看房", businessType = BusinessType.UPDATE)
    public Result<Void> process(@Valid @RequestBody AppointmentProcessBody body) {
        appointmentService.processAppointment(body.getId(), body.getStatus());
        return Result.success();
    }

    /** 本人取消（服务层校验归属） */
    @PutMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        appointmentService.cancelAppointment(id);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('order:appointment:remove')")
    @Log(title = "预约看房", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        appointmentService.deleteAppointmentByIds(ids);
        return Result.success();
    }
}