package com.biye2026.listing.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * C 端门户房源搜索条件。
 * 服务端强制 status=1（已上架）与 type=0（出租中/待售），客户端传入无效；
 * keyword 为地址或小区名模糊匹配。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PortalHouseQuery extends PageQuery {

    /** 关键词：地址 / 小区名模糊 */
    private String keyword;

    /** 小区ID */
    private Long communityId;

    /** 价格下限 */
    private BigDecimal minPrice;

    /** 价格上限 */
    private BigDecimal maxPrice;

    /** 户型（模糊，如 3室2厅） */
    private String layout;

    /** 装修：毛坯/简装/精装/豪装 */
    private String decoration;

    /** 朝向 */
    private String orientation;

    /** 房产类型 */
    private String houseType;

    /** 排序：newest（默认）/ price_asc / price_desc */
    private String sort;
}