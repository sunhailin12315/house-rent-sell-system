package com.biye2026.stat.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 统计总览 VO（仪表盘头部卡片）。
 */
@Data
public class StatOverviewVo {

    /** 小区数 */
    private Long communityCount;
    /** 楼栋数 */
    private Long buildingCount;

    /** 租房房源总数 */
    private Long leaseTotal;
    /** 在租房源（已上架且出租中） */
    private Long leaseAvailable;
    /** 已租房源 */
    private Long leaseRented;

    /** 售房房源总数 */
    private Long sellTotal;
    /** 在售房源（已上架且待售） */
    private Long sellAvailable;
    /** 已售房源 */
    private Long sellSold;

    /** 待审核租房订单 */
    private Long pendingLeaseOrders;
    /** 待审核售房订单 */
    private Long pendingSellOrders;

    /** 租房累计成交金额（已支付实付合计） */
    private BigDecimal leasePaidAmount;
    /** 售房累计成交金额（已支付实付合计） */
    private BigDecimal sellPaidAmount;
}