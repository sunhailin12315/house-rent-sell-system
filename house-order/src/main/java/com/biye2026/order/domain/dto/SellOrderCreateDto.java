package com.biye2026.order.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 售房下单请求体。房源快照、订单号、状态、user_id 均由服务端生成/覆盖。
 */
@Data
public class SellOrderCreateDto {

    @NotNull(message = "房源ID不能为空")
    private Long houseId;

    /** 买家姓名（默认取当前用户昵称） */
    private String userName;

    /** 买家电话 */
    private String userMobile;

    /** 实际支付金额（定金/首付，默认取售价） */
    private BigDecimal userMoney;

    /** 买家备注/要求 */
    private String userRemark;
}