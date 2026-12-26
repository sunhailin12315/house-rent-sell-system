package com.biye2026.community.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 楼栋查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BuildingQuery extends PageQuery {

    /** 所属小区ID */
    private Long communityId;

    /** 楼栋号（模糊） */
    private String buildingNo;
}