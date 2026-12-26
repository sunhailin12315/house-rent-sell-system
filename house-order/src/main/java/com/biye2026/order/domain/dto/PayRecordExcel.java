package com.biye2026.order.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 支付流水 Excel 导出行。
 */
@Data
public class PayRecordExcel {

    @ExcelProperty("流水ID")
    @ColumnWidth(10)
    private Long id;

    @ExcelProperty("订单编号")
    @ColumnWidth(22)
    private String orderNo;

    @ExcelProperty("订单类别")
    @ColumnWidth(10)
    private String orderKind;

    @ExcelProperty("支付金额(元)")
    @ColumnWidth(13)
    private BigDecimal amount;

    @ExcelProperty("支付渠道")
    @ColumnWidth(10)
    private String channel;

    @ExcelProperty("交易号")
    @ColumnWidth(24)
    private String tradeNo;

    @ExcelProperty("支付状态")
    @ColumnWidth(10)
    private String statusText;

    @ExcelProperty("支付时间")
    @ColumnWidth(20)
    private String payTime;
}