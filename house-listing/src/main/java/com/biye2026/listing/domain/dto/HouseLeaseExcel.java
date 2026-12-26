package com.biye2026.listing.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 租房房源 Excel 行（导入/导出共用；导入时按表头名称匹配列）。
 * 小区名称列用于导入时反查 community_id（小区须先存在）。
 */
@Data
public class HouseLeaseExcel {

    @ExcelProperty("小区名称")
    @ColumnWidth(18)
    private String communityName;

    @ExcelProperty("房产地址")
    @ColumnWidth(35)
    private String address;

    @ExcelProperty("租金(元/月)")
    @ColumnWidth(14)
    private BigDecimal houseMoney;

    @ExcelProperty("押金(元)")
    @ColumnWidth(12)
    private BigDecimal initMoney;

    @ExcelProperty("面积(㎡)")
    @ColumnWidth(10)
    private BigDecimal houseSize;

    @ExcelProperty("房产类型")
    @ColumnWidth(10)
    private String houseType;

    @ExcelProperty("户型")
    @ColumnWidth(14)
    private String layout;

    @ExcelProperty("所在楼层")
    @ColumnWidth(10)
    private Integer floor;

    @ExcelProperty("总楼层")
    @ColumnWidth(10)
    private Integer totalFloor;

    @ExcelProperty("朝向")
    @ColumnWidth(8)
    private String orientation;

    @ExcelProperty("装修")
    @ColumnWidth(8)
    private String decoration;

    @ExcelProperty("房东姓名")
    @ColumnWidth(12)
    private String houseOwner;

    @ExcelProperty("联系电话")
    @ColumnWidth(15)
    private String mobile;

    @ExcelProperty("房源描述")
    @ColumnWidth(40)
    private String description;
}