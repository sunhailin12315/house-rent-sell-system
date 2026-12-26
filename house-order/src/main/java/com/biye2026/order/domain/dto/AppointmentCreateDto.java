package com.biye2026.order.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约看房请求体（会员下单侧）。agent_id 由服务端按房源 seller_id 自动带出。
 */
@Data
public class AppointmentCreateDto {

    @NotNull(message = "房源ID不能为空")
    private Long houseId;

    /** 房源类别：lease/sell */
    @NotNull(message = "房源类别不能为空")
    private String houseKind;

    /** 预约看房时间 */
    @NotNull(message = "预约时间不能为空")
    private LocalDateTime appointTime;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactMobile;

    /** 备注 */
    private String remark;
}