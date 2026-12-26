package com.biye2026.order.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水实体（对应 pay_record 表，论文支付环节落库，支持幂等/对账）。
 * 支付状态：0处理中 1成功 2失败。当前为模拟支付（channel=MOCK），预留 ALIPAY/WECHAT 扩展。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pay_record")
public class PayRecord extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 订单编号 */
    private String orderNo;

    /** 订单类别：lease/sell */
    private String orderKind;

    /** 支付金额 */
    private BigDecimal amount;

    /** 支付渠道：MOCK/ALIPAY/WECHAT */
    private String channel;

    /** 第三方交易号 */
    private String tradeNo;

    /** 支付状态：0处理中 1成功 2失败 */
    private Integer status;

    /** 支付完成时间 */
    private LocalDateTime payTime;
}