package com.biye2026.order.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 支付流水查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PayRecordQuery extends PageQuery {

    private String orderNo;
    private String orderKind;
    private Integer status;
    private String channel;
    private String beginTime;
    private String endTime;
}