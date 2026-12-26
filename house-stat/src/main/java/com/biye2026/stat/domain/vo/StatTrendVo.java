package com.biye2026.stat.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 月度趋势 VO（近 N 个月订单量与成交额）。
 */
@Data
public class StatTrendVo {

    /** 月份 yyyy-MM */
    private String month;
    /** 租房订单数 */
    private Long leaseOrderCount;
    /** 售房订单数 */
    private Long sellOrderCount;
    /** 租房成交额（已支付） */
    private BigDecimal leaseAmount;
    /** 售房成交额（已支付） */
    private BigDecimal sellAmount;
}