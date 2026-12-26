package com.biye2026.stat.domain.vo;

import lombok.Data;

/**
 * 小区维度房源统计 VO。
 */
@Data
public class CommunityStatVo {

    private String communityName;
    /** 租房房源数 */
    private Long leaseCount;
    /** 售房房源数 */
    private Long sellCount;
}