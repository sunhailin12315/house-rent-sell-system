package com.biye2026.community.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 小区查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CommunityQuery extends PageQuery {

    /** 小区名称（模糊） */
    private String name;

    /** 所属区域（模糊） */
    private String region;
}