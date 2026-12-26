package com.biye2026.order.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 租房下单请求体。房源快照、订单号、状态、user_id 均由服务端生成/覆盖，客户端不可指定。
 */
@Data
public class LeaseOrderCreateDto {

    @NotNull(message = "房源ID不能为空")
    private Long houseId;

    /** 租客姓名（默认取当前用户昵称） */
    private String userName;

    /** 租客电话 */
    private String userMobile;

    /** 租期开始 */
    private LocalDate leaseStart;

    /** 租期结束 */
    private LocalDate leaseEnd;

    /** 实际支付金额（默认取租金） */
    private BigDecimal userMoney;

    /** 租客备注/要求 */
    private String userRemark;
}