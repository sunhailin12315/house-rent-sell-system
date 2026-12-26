package com.biye2026.order.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 预约看房查询条件。数据范围：会员只看本人、经纪人只看跟进单、管理员全部。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppointmentQuery extends PageQuery {

    private Long houseId;
    private String houseKind;
    private Integer status;
    private Long userId;
    private Long agentId;
    private String contactMobile;
    private String beginTime;
    private String endTime;
}