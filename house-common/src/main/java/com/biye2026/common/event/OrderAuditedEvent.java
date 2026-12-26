package com.biye2026.common.event;

import lombok.Getter;

/**
 * 订单审核事件：订单审核通过/拒绝后发布，用于给会员生成业务通知。
 */
@Getter
public class OrderAuditedEvent {

    /** 订单类别：lease/sell */
    private final String orderType;
    /** 订单ID */
    private final Long orderId;
    /** 下单会员ID */
    private final Long memberId;
    /** 房源卖方ID */
    private final Long sellerId;
    /** 是否审核通过 */
    private final boolean pass;
    /** 审核备注 */
    private final String auditRemark;

    public OrderAuditedEvent(String orderType, Long orderId, Long memberId,
                             Long sellerId, boolean pass, String auditRemark) {
        this.orderType = orderType;
        this.orderId = orderId;
        this.memberId = memberId;
        this.sellerId = sellerId;
        this.pass = pass;
        this.auditRemark = auditRemark;
    }
}
