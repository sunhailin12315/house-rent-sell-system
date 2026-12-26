package com.biye2026.stat.mapper;

import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计模块专用只读 Mapper：直接跨表聚合 SQL（模块化单体内允许 SQL 级引用，无 Java 依赖）。
 * 所有查询均带 del_flag=0 过滤。
 */
public interface StatMapper {

    // ---------------- 总览计数 ----------------

    @Select("SELECT COUNT(*) FROM community WHERE del_flag = 0")
    Long countCommunity();

    @Select("SELECT COUNT(*) FROM building WHERE del_flag = 0")
    Long countBuilding();

    @Select("SELECT COUNT(*) FROM house_lease WHERE del_flag = 0")
    Long countLeaseTotal();

    @Select("SELECT COUNT(*) FROM house_lease WHERE del_flag = 0 AND status = 1 AND type = 0")
    Long countLeaseAvailable();

    @Select("SELECT COUNT(*) FROM house_lease WHERE del_flag = 0 AND type = 1")
    Long countLeaseRented();

    @Select("SELECT COUNT(*) FROM house_sell WHERE del_flag = 0")
    Long countSellTotal();

    @Select("SELECT COUNT(*) FROM house_sell WHERE del_flag = 0 AND status = 1 AND type = 0")
    Long countSellAvailable();

    @Select("SELECT COUNT(*) FROM house_sell WHERE del_flag = 0 AND type = 1")
    Long countSellSold();

    @Select("SELECT COUNT(*) FROM house_lease_order WHERE del_flag = 0 AND status = 0")
    Long countPendingLeaseOrders();

    @Select("SELECT COUNT(*) FROM house_sell_order WHERE del_flag = 0 AND status = 0")
    Long countPendingSellOrders();

    /** C 端门户数据条：累计成交单数（租+售已支付） */
    @Select("SELECT (SELECT COUNT(*) FROM house_lease_order WHERE del_flag = 0 AND pay_status = 1) "
            + "+ (SELECT COUNT(*) FROM house_sell_order WHERE del_flag = 0 AND pay_status = 1)")
    Long countPaidOrders();

    // ---------------- 成交金额（已支付订单实付合计） ----------------

    @Select("SELECT COALESCE(SUM(user_money), 0) FROM house_lease_order WHERE del_flag = 0 AND pay_status = 1")
    java.math.BigDecimal sumLeasePaidAmount();

    @Select("SELECT COALESCE(SUM(user_money), 0) FROM house_sell_order WHERE del_flag = 0 AND pay_status = 1")
    java.math.BigDecimal sumSellPaidAmount();

    // ---------------- 月度趋势（近 N 个月，参数化） ----------------

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m') AS m, COUNT(*) AS cnt, "
            + "COALESCE(SUM(CASE WHEN pay_status = 1 THEN user_money ELSE 0 END), 0) AS amt "
            + "FROM house_lease_order WHERE del_flag = 0 "
            + "AND create_time >= DATE_SUB(CURDATE(), INTERVAL #{months} MONTH) "
            + "GROUP BY m ORDER BY m")
    List<Map<String, Object>> leaseMonthlyTrend(Integer months);

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m') AS m, COUNT(*) AS cnt, "
            + "COALESCE(SUM(CASE WHEN pay_status = 1 THEN user_money ELSE 0 END), 0) AS amt "
            + "FROM house_sell_order WHERE del_flag = 0 "
            + "AND create_time >= DATE_SUB(CURDATE(), INTERVAL #{months} MONTH) "
            + "GROUP BY m ORDER BY m")
    List<Map<String, Object>> sellMonthlyTrend(Integer months);

    // ---------------- 小区维度房源统计 ----------------

    @Select("SELECT c.name AS name, COUNT(h.id) AS cnt FROM community c "
            + "LEFT JOIN house_lease h ON h.community_id = c.id AND h.del_flag = 0 "
            + "WHERE c.del_flag = 0 GROUP BY c.id, c.name ORDER BY c.id")
    List<Map<String, Object>> leaseCountByCommunity();

    @Select("SELECT c.name AS name, COUNT(h.id) AS cnt FROM community c "
            + "LEFT JOIN house_sell h ON h.community_id = c.id AND h.del_flag = 0 "
            + "WHERE c.del_flag = 0 GROUP BY c.id, c.name ORDER BY c.id")
    List<Map<String, Object>> sellCountByCommunity();
}