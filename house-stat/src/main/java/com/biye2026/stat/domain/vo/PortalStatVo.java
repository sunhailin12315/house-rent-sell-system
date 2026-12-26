package com.biye2026.stat.domain.vo;

import lombok.Data;

/**
 * C 端门户首页数据条 VO（公开只读聚合，无敏感数据）。
 */
@Data
public class PortalStatVo {

    /** 在售房源（已上架且待售） */
    private Long sellAvailable;

    /** 在租房源（已上架且出租中） */
    private Long leaseAvailable;

    /** 覆盖小区数 */
    private Long communityCount;

    /** 累计成交单数（租+售已支付订单） */
    private Long paidOrderCount;
}