package com.biye2026.common.core.domain;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

import java.io.Serializable;

/**
 * 分页请求参数基类。列表查询 DTO 可继承此类。
 */
@Data
public class PageQuery implements Serializable {

    /** 页码，从 1 开始 */
    private Integer pageNum = 1;
    /** 每页条数 */
    private Integer pageSize = 10;
    /** 排序字段（可选） */
    private String orderByColumn;
    /** 排序方向：asc / desc（可选） */
    private String isAsc;

    public <T> Page<T> toPage() {
        long current = (pageNum == null || pageNum < 1) ? 1L : pageNum;
        long size = (pageSize == null || pageSize < 1) ? 10L : pageSize;
        if (size > 500) {
            size = 500L; // 防止恶意超大分页
        }
        return new Page<>(current, size);
    }
}