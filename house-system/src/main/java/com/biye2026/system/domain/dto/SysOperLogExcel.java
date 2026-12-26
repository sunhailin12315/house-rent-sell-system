package com.biye2026.system.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 操作日志 Excel 导出行（不含请求参数/返回结果大字段，避免膨胀）。
 */
@Data
public class SysOperLogExcel {

    @ExcelProperty("模块标题")
    @ColumnWidth(15)
    private String title;

    @ExcelProperty("业务类型")
    @ColumnWidth(10)
    private String businessTypeText;

    @ExcelProperty("操作人")
    @ColumnWidth(12)
    private String operName;

    @ExcelProperty("请求方式")
    @ColumnWidth(10)
    private String requestMethod;

    @ExcelProperty("请求URL")
    @ColumnWidth(35)
    private String operUrl;

    @ExcelProperty("主机地址")
    @ColumnWidth(15)
    private String operIp;

    @ExcelProperty("状态")
    @ColumnWidth(8)
    private String statusText;

    @ExcelProperty("消耗时间(ms)")
    @ColumnWidth(13)
    private Long costTime;

    @ExcelProperty("操作时间")
    @ColumnWidth(20)
    private String operTime;

    @ExcelProperty("错误消息")
    @ColumnWidth(40)
    private String errorMsg;
}