package com.biye2026.system.domain.dto;

import com.biye2026.common.core.domain.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 操作日志查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SysOperLogQuery extends PageQuery {

    private String title;
    private String businessType;
    private String operName;
    private Integer status;
    private String beginTime;
    private String endTime;
}