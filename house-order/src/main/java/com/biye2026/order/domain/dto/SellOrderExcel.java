package com.biye2026.order.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 售房订单 Excel 导出行。
 */
@Data
public class SellOrderExcel {

    @ExcelProperty("订单编号")
    @ColumnWidth(22)
    private String orderNo;

    @ExcelProperty("房产地址")
    @ColumnWidth(35)
    private String address;

    @ExcelProperty("售价(元)")
    @ColumnWidth(14)
    private BigDecimal houseMoney;

    @ExcelProperty("面积(㎡)")
    @ColumnWidth(10)
    private BigDecimal houseSize;

    @ExcelProperty("买家姓名")
    @ColumnWidth(12)
    private String userName;

    @ExcelProperty("买家电话")
    @ColumnWidth(15)
    private String userMobile;

    @ExcelProperty("实付金额(元)")
    @ColumnWidth(13)
    private BigDecimal userMoney;

    @ExcelProperty("订单状态")
    @ColumnWidth(14)
    private String statusText;

    @ExcelProperty("支付状态")
    @ColumnWidth(10)
    private String payStatusText;

    @ExcelProperty("下单时间")
    @ColumnWidth(20)
    private String createTime;
}