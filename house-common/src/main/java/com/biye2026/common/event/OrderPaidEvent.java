package com.biye2026.common.event;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * 订单支付成功事件：用于给房源卖方生成业务通知。
 */
@Getter
public class OrderPaidEvent {

    /** 订单类别：lease/sell */
    private final String orderType;
    /** 订单ID */
    private final Long orderId;
    /** 下单会员ID */
    private final Long memberId;
    /** 房源卖方ID */
    private final Long sellerId;
    /** 支付金额 */
    private final BigDecimal amount;

    public OrderPaidEvent(String orderType, Long orderId, Long memberId,
                          Long sellerId, BigDecimal amount) {
        this.orderType = orderType;
        this.orderId = orderId;
        this.memberId = memberId;
        this.sellerId = sellerId;
        this.amount = amount;
    }
}
