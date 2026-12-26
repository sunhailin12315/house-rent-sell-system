package com.biye2026.common.utils;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;

/**
 * 分页工具（对应论文 PageUtil.initMpPage）。
 */
public class PageUtil {

    /** 由分页请求构造 MyBatis-Plus 分页对象 */
    public static <T> com.baomidou.mybatisplus.extension.plugins.pagination.Page<T> initMpPage(PageQuery query) {
        return query.toPage();
    }

    /** MyBatis-Plus IPage 转统一分页返回体 */
    public static <T> PageResult<T> toPageResult(IPage<T> page) {
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    private PageUtil() {
    }
}