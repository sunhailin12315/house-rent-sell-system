package com.biye2026.common.event;

import lombok.Getter;

/**
 * 预约看房处理事件：确认/完成/取消后发布，用于给会员生成业务通知。
 */
@Getter
public class AppointmentProcessedEvent {

    /** 预约ID */
    private final Long appointmentId;
    /** 预约会员ID */
    private final Long userId;
    /** 处理人（卖方/经纪人）ID */
    private final Long agentId;
    /** 目标状态：1已确认 2已完成 3已取消 */
    private final Integer targetStatus;

    public AppointmentProcessedEvent(Long appointmentId, Long userId,
                                     Long agentId, Integer targetStatus) {
        this.appointmentId = appointmentId;
        this.userId = userId;
        this.agentId = agentId;
        this.targetStatus = targetStatus;
    }
}
