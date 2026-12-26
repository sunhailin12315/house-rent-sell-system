package com.biye2026.stat.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 小区房源统计 Excel 导出行。
 */
@Data
public class CommunityStatExcel {

    @ExcelProperty("小区名称")
    @ColumnWidth(22)
    private String communityName;

    @ExcelProperty("租房房源数")
    @ColumnWidth(13)
    private Long leaseCount;

    @ExcelProperty("售房房源数")
    @ColumnWidth(13)
    private Long sellCount;
}