package com.biye2026.order.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 租房订单实体（对应 house_lease_order 表，基于论文表 4-3 补充 order_no/租期/状态机/支付状态）。
 * 下单时保存房源快照字段，房源后续变更不影响历史订单。
 * 状态机：0待审核 → 1审核通过待支付 → 3已支付 → 4已完成；0 → 2审核拒绝；0/1 → 5已取消。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("house_lease_order")
public class HouseLeaseOrder extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 订单编号 */
    private String orderNo;

    /** 关联租房ID */
    private Long houseId;

    /** 小区ID（快照） */
    private Long communityId;

    /** 房产地址（下单快照） */
    private String address;

    /** 租金（下单快照） */
    private BigDecimal houseMoney;

    /** 面积（快照） */
    private BigDecimal houseSize;

    /** 房产类型（快照） */
    private String houseType;

    /** 户型（快照） */
    private String layout;

    /** 房东/经纪人ID */
    private Long sellerId;

    /** 下单会员ID */
    private Long userId;

    /** 租客姓名 */
    private String userName;

    /** 租客电话 */
    private String userMobile;

    /** 用户实际支付金额 */
    private BigDecimal userMoney;

    /** 租期开始 */
    private LocalDate leaseStart;

    /** 租期结束 */
    private LocalDate leaseEnd;

    /** 租客备注/要求 */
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