package com.biye2026.listing.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 房源多图保存请求体。
 */
@Data
public class HouseImageBody {

    @NotNull(message = "房源ID不能为空")
    private Long houseId;

    /** 图片 URL 列表（按顺序存 sort） */
    private List<String> urls;
}