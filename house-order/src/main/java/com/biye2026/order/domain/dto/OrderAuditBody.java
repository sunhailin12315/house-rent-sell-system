package com.biye2026.order.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 订单审核请求体（经纪人/管理员操作）。
 */
@Data
public class OrderAuditBody {

    @NotNull(message = "订单ID不能为空")
    private Long id;

    /** true 通过（→1待支付），false 拒绝（→2） */
    @NotNull(message = "审核结果不能为空")
    private Boolean pass;

    /** 审核意见 */
    private String auditRemark;
}