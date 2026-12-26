package com.biye2026.stat.service;

import com.biye2026.stat.domain.vo.CommunityStatVo;
import com.biye2026.stat.domain.vo.PortalStatVo;
import com.biye2026.stat.domain.vo.StatOverviewVo;
import com.biye2026.stat.domain.vo.StatTrendVo;
import com.biye2026.stat.mapper.StatMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计服务：总览、月度趋势、小区维度统计（只读聚合，独立 SQL Mapper，无业务模块 Java 依赖）。
 */
@Service
public class StatService {

    @Autowired
    private StatMapper statMapper;

    public StatOverviewVo overview() {
        StatOverviewVo vo = new StatOverviewVo();
        vo.setCommunityCount(statMapper.countCommunity());
        vo.setBuildingCount(statMapper.countBuilding());
        vo.setLeaseTotal(statMapper.countLeaseTotal());
        vo.setLeaseAvailable(statMapper.countLeaseAvailable());
        vo.setLeaseRented(statMapper.countLeaseRented());
        vo.setSellTotal(statMapper.countSellTotal());
        vo.setSellAvailable(statMapper.countSellAvailable());
        vo.setSellSold(statMapper.countSellSold());
        vo.setPendingLeaseOrders(statMapper.countPendingLeaseOrders());
        vo.setPendingSellOrders(statMapper.countPendingSellOrders());
        vo.setLeasePaidAmount(statMapper.sumLeasePaidAmount());
        vo.setSellPaidAmount(statMapper.sumSellPaidAmount());
        return vo;
    }

    /** C 端门户数据条：在售/在租/小区数/累计成交（公开只读） */
    public PortalStatVo portalOverview() {
        PortalStatVo vo = new PortalStatVo();
        vo.setSellAvailable(statMapper.countSellAvailable());
        vo.setLeaseAvailable(statMapper.countLeaseAvailable());
        vo.setCommunityCount(statMapper.countCommunity());
        vo.setPaidOrderCount(statMapper.countPaidOrders());
        return vo;
    }

    /** 月度趋势：合并租房/售房两条序列，补齐没有数据的月份（近 months 个月，含当前月） */
    public List<StatTrendVo> trend(Integer months) {
        int n = (months == null || months < 1) ? 6 : Math.min(months, 24);
        Map<String, Long> leaseCnt = toCountMap(statMapper.leaseMonthlyTrend(n));
        Map<String, BigDecimal> leaseAmt = toAmountMap(statMapper.leaseMonthlyTrend(n));
        Map<String, Long> sellCnt = toCountMap(statMapper.sellMonthlyTrend(n));
        Map<String, BigDecimal> sellAmt = toAmountMap(statMapper.sellMonthlyTrend(n));

        // 生成最近 n 个月的月份轴（含当前月）
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        List<StatTrendVo> result = new ArrayList<>();
        LocalDate first = LocalDate.now().withDayOfMonth(1).minusMonths(n - 1L);
        for (int i = 0; i < n; i++) {
            String month = first.plusMonths(i).format(fmt);
            StatTrendVo vo = new StatTrendVo();
            vo.setMonth(month);
            vo.setLeaseOrderCount(leaseCnt.getOrDefault(month, 0L));
            vo.setSellOrderCount(sellCnt.getOrDefault(month, 0L));
            vo.setLeaseAmount(leaseAmt.getOrDefault(month, BigDecimal.ZERO));
            vo.setSellAmount(sellAmt.getOrDefault(month, BigDecimal.ZERO));
            result.add(vo);
        }
        return result;
    }

    /** 小区维度：租房/售房房源数合并 */
    public List<CommunityStatVo> communityStats() {
        Map<String, Long> leaseMap = new HashMap<>();
        for (Map<String, Object> row : statMapper.leaseCountByCommunity()) {
            leaseMap.put(str(row.get("name")), toLong(row.get("cnt")));
        }
        List<CommunityStatVo> result = new ArrayList<>();
        for (Map<String, Object> row : statMapper.sellCountByCommunity()) {
            String name = str(row.get("name"));
            CommunityStatVo vo = new CommunityStatVo();
            vo.setCommunityName(name);
            vo.setLeaseCount(leaseMap.getOrDefault(name, 0L));
            vo.setSellCount(toLong(row.get("cnt")));
            result.add(vo);
        }
        return result;
    }

    private Map<String, Long> toCountMap(List<Map<String, Object>> rows) {
        Map<String, Long> map = new HashMap<>();
        for (Map<String, Object> row : rows) {
            map.put(str(row.get("m")), toLong(row.get("cnt")));
        }
        return map;
    }

    private Map<String, BigDecimal> toAmountMap(List<Map<String, Object>> rows) {
        Map<String, BigDecimal> map = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object amt = row.get("amt");
            map.put(str(row.get("m")), amt instanceof BigDecimal b ? b : BigDecimal.ZERO);
        }
        return map;
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private Long toLong(Object o) {
        return o instanceof Number n ? n.longValue() : 0L;
    }
}