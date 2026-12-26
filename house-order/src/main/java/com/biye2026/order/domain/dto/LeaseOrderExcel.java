package com.biye2026.order.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 租房订单 Excel 导出行。
 */
@Data
public class LeaseOrderExcel {

    @ExcelProperty("订单编号")
    @ColumnWidth(22)
    private String orderNo;

    @ExcelProperty("房产地址")
    @ColumnWidth(35)
    private String address;

    @ExcelProperty("户型")
    @ColumnWidth(14)
    private String layout;

    @ExcelProperty("租金(元/月)")
    @ColumnWidth(13)
    private BigDecimal houseMoney;

    @ExcelProperty("面积(㎡)")
    @ColumnWidth(10)
    private BigDecimal houseSize;

    @ExcelProperty("租客姓名")
    @ColumnWidth(12)
    private String userName;

    @ExcelProperty("租客电话")
    @ColumnWidth(15)
    private String userMobile;

    @ExcelProperty("租期开始")
    @ColumnWidth(12)
    private String leaseStart;

    @ExcelProperty("租期结束")
    @ColumnWidth(12)
    private String leaseEnd;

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