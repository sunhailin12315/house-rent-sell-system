package com.biye2026.order.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.order.domain.PayRecord;
import com.biye2026.order.domain.dto.PayRecordExcel;
import com.biye2026.order.domain.dto.PayRecordQuery;
import com.biye2026.order.mapper.PayRecordMapper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 支付流水服务：分页查询、导出。流水由订单支付流程写入（模拟渠道 MOCK）。
 */
@Service
public class PayRecordService extends ServiceImpl<PayRecordMapper, PayRecord> {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public IPage<PayRecord> selectPayPage(PayRecordQuery query) {
        return this.page(PageUtil.initMpPage(query), buildWrapper(query));
    }

    private LambdaQueryWrapper<PayRecord> buildWrapper(PayRecordQuery query) {
        LambdaQueryWrapper<PayRecord> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getOrderNo())) {
                qw.like(PayRecord::getOrderNo, query.getOrderNo());
            }
            if (StrUtil.isNotBlank(query.getOrderKind())) {
                qw.eq(PayRecord::getOrderKind, query.getOrderKind());
            }
            if (query.getStatus() != null) {
                qw.eq(PayRecord::getStatus, query.getStatus());
            }
            if (StrUtil.isNotBlank(query.getChannel())) {
                qw.eq(PayRecord::getChannel, query.getChannel());
            }
            if (StrUtil.isNotBlank(query.getBeginTime())) {
                qw.ge(PayRecord::getPayTime, query.getBeginTime());
            }
            if (StrUtil.isNotBlank(query.getEndTime())) {
                qw.le(PayRecord::getPayTime, query.getEndTime());
            }
        }
        qw.orderByDesc(PayRecord::getPayTime).orderByDesc(PayRecord::getId);
        return qw;
    }

    public List<PayRecordExcel> exportList(PayRecordQuery query) {
        List<PayRecord> records = this.list(buildWrapper(query));
        List<PayRecordExcel> result = new ArrayList<>();
        for (PayRecord r : records) {
            PayRecordExcel e = new PayRecordExcel();
            e.setId(r.getId());
            e.setOrderNo(r.getOrderNo());
            e.setOrderKind("sell".equals(r.getOrderKind()) ? "售房" : "租房");
            e.setAmount(r.getAmount());
            e.setChannel(r.getChannel());
            e.setTradeNo(r.getTradeNo());
            e.setStatusText(statusText(r.getStatus()));
            e.setPayTime(r.getPayTime() != null ? r.getPayTime().format(DT) : "");
            result.add(e);
        }
        return result;
    }

    public static String statusText(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "处理中";
            case 1 -> "成功";
            case 2 -> "失败";
            default -> "未知";
        };
    }
}