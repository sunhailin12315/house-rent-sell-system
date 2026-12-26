package com.biye2026.chat.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 跨模块只读房源视图（由本模块 mapper 直接查询 house_lease / house_sell，无 Java 业务依赖）。
 */
@Data
public class HouseInfoVo implements Serializable {

    private Long id;
    private String address;
    private BigDecimal price;
    private String layout;
    private BigDecimal houseSize;
    private String imageUrl;
    private Integer status;
    /** lease: 0出租中 1已租；sell: 0待售 1已售 */
    private Integer type;
    private Long sellerId;
    /** 房源类别：lease / sell（仅卖方房源选择器返回时填充） */
    private String houseKind;
}
