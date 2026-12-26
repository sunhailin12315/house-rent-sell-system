package com.biye2026.common.core.domain;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分页返回结果。前端 Ant Design Table 读取 data.records 与 data.total。
 */
@Data
public class PageResult<T> implements Serializable {

    /** 当前页数据集合 */
    private List<T> records;
    /** 总记录数 */
    private Long total;
    /** 当前页码 */
    private Long current;
    /** 每页条数 */
    private Long size;

    public PageResult() {
    }

    public PageResult(List<T> records, Long total, Long current, Long size) {
        this.records = records;
        this.total = total;
        this.current = current;
        this.size = size;
    }
}