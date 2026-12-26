package com.biye2026.listing.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 房源上下架请求体。
 */
@Data
public class HouseStatusBody {

    @NotNull(message = "房源ID不能为空")
    private Long id;

    /** 目标状态：1上架 3下架 */
    @NotNull(message = "目标状态不能为空")
    private Integer status;
}