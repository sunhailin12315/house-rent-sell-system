package com.biye2026.listing.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 售房房源查询条件。非员工（会员）查询时服务层强制 status=1。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class HouseSellQuery extends PageQuery {

    private Long communityId;
    private String address;
    private String houseType;
    private String layout;
    private String decoration;
    private String orientation;
    /** 审核状态：0待审核 1已上架 2审核拒绝 3已下架 */
    private Integer status;
    /** 出售状态：0待售 1已售 */
    private Integer type;
    private BigDecimal minHouseMoney;
    private BigDecimal maxHouseMoney;
    private Long sellerId;
}