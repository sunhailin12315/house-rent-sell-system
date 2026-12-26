package com.biye2026.community.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 楼栋实体（对应 building 表）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("building")
public class Building extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 所属小区ID */
    private Long communityId;

    /** 楼栋号，如 1栋 */
    private String buildingNo;

    /** 单元数 */
    private Integer unitCount;

    /** 楼层数 */
    private Integer floorCount;

    /** 总户数 */
    private Integer totalHouseholds;

    /** 备注 */
    private String description;

    /** 小区名称（联查回显，非持久化字段） */
    @TableField(exist = false)
    private String communityName;
}