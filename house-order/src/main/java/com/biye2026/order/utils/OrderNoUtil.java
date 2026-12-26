package com.biye2026.order.utils;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;

import java.util.Date;

/**
 * 订单号生成：前缀(L租/S售) + yyyyMMddHHmmss + 4位随机数，共19位（VARCHAR(32) 内，全局唯一由 uk_order_no 兜底）。
 */
public final class OrderNoUtil {

    public static final String PREFIX_LEASE = "L";
    public static final String PREFIX_SELL = "S";

    public static String next(String prefix) {
        return prefix + DateUtil.format(new Date(), "yyyyMMddHHmmss") + RandomUtil.randomNumbers(4);
    }

    private OrderNoUtil() {
    }
}