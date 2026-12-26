package com.biye2026.listing.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 房源图片实体（对应 house_image 表，改进论文 image_url/2/3 三列硬编码为图片表，支持多图）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("house_image")
public class HouseImage extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 房源ID */
    private Long houseId;

    /** 房源类别：lease/sell */
    private String houseKind;

    /** 图片URL */
    private String url;

    /** 排序 */
    private Integer sort;
}