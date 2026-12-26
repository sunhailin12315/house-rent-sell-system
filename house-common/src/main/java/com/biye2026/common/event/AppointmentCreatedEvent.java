package com.biye2026.common.event;

import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 预约看房创建事件：用于给卖方（经纪人/房主）生成新预约通知。
 */
@Getter
public class AppointmentCreatedEvent {

    /** 预约ID */
    private final Long appointmentId;
    /** 预约会员ID */
    private final Long userId;
    /** 房源卖方/经纪人ID */
    private final Long agentId;
    /** 房源ID */
    private final Long houseId;
    /** 房源类别：lease/sell */
    private final String houseKind;
    /** 预约看房时间 */
    private final LocalDateTime appointTime;

    public AppointmentCreatedEvent(Long appointmentId, Long userId, Long agentId,
                                   Long houseId, String houseKind, LocalDateTime appointTime) {
        this.appointmentId = appointmentId;
        this.userId = userId;
        this.agentId = agentId;
        this.houseId = houseId;
        this.houseKind = houseKind;
        this.appointTime = appointTime;
    }
}
