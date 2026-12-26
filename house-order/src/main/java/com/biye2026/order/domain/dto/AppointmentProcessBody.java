package com.biye2026.order.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 预约处理请求体（经纪人/管理员操作）。
 * 目标状态：1已确认 2已完成 3已取消；流转合法性由服务层校验。
 */
@Data
public class AppointmentProcessBody {

    @NotNull(message = "预约ID不能为空")
    private Long id;

    @NotNull(message = "目标状态不能为空")
    private Integer status;
}