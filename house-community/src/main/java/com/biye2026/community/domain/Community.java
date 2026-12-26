package com.biye2026.community.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 小区实体（对应 community 表，论文 5.2 小区管理，正文缺失表结构，按 6.3 补齐）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("community")
public class Community extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 小区名称 */
    private String name;

    /** 小区地址 */
    private String address;

    /** 所属区域/行政区 */
    private String region;

    /** 经度 */
    private BigDecimal longitude;

    /** 纬度 */
    private BigDecimal latitude;

    /** 楼栋总数 */
    private Integer totalBuildings;

    /** 总户数 */
    private Integer totalHouseholds;

    /** 物业公司 */
    private String propertyCompany;

    /** 物业联系方式 */
    private String pmContact;

    /** 配套设施 */
    private String facility;

    /** 建成年份 */
    private Integer buildYear;

    /** 小区简介 */
    private String description;
}