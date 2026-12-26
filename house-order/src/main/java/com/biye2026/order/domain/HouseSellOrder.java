package com.biye2026.order.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 售房订单实体（对应 house_sell_order 表，修正论文表 4-4：补齐 house_id/user_id/status/user_money 等主链路字段）。
 * 状态机同租房订单；支付成功后房源标记已售（house_sell.type=1，条件更新防并发）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("house_sell_order")
public class HouseSellOrder extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 订单编号 */
    private String orderNo;

    /** 关联售房ID */
    private Long houseId;

    /** 小区ID（快照） */
    private Long communityId;

    /** 房产地址（快照） */
    private String address;

    /** 售价（快照） */
    private BigDecimal houseMoney;

    /** 面积（快照） */
    private BigDecimal houseSize;

    /** 房产类型（快照） */
    private String houseType;

    /** 房东姓名（快照） */
    private String houseOwner;

    /** 卖家/经纪人ID */
    private Long sellerId;

    /** 下单买家ID */
    private Long userId;

    /** 买家姓名 */
    private String userName;

    /** 买家电话 */
    private String userMobile;

    /** 用户实际支付金额（定金/首付） */
    private BigDecimal userMoney;

    /** 买家备注/要求 */
    private String userRemark;

    /** 订单状态：0待审核 1审核通过待支付 2审核拒绝 3已支付 4已完成 5已取消 */
    private Integer status;

    /** 支付状态：0未支付 1已支付 */
    private Integer payStatus;

    /** 审核意见 */
    private String auditRemark;

    /** 审核人ID */
    private Long auditorId;

    /** 支付时间 */
    private LocalDateTime payTime;
}