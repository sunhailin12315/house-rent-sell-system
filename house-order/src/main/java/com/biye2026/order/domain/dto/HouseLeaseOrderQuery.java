package com.biye2026.order.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租房订单查询条件。数据范围由服务层控制：会员只看本人、经纪人只看名下房源订单、管理员全部。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class HouseLeaseOrderQuery extends PageQuery {

    private String orderNo;
    private Long houseId;
    private Integer status;
    private Integer payStatus;
    private Long userId;
    private Long sellerId;
    private String userName;
    private String beginTime;
    private String endTime;
}