package com.biye2026.listing.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 房源收藏实体（对应 house_favorite 表，用户行为关系表）。
 * 有意不继承 BaseEntity：无审计与逻辑删除需求，物理删除 + DB 唯一键 (user_id, house_kind, house_id) 兜底，
 * 理由见 docs/portal-design.md §4.3。
 */
@Data
@TableName("house_favorite")
public class HouseFavorite implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 收藏人用户ID */
    private Long userId;

    /** 房源类别：lease/sell */
    private String houseKind;

    /** 房源ID */
    private Long houseId;

    /** 收藏时间（服务层手动赋值，无自动填充） */
    private LocalDateTime createTime;
}