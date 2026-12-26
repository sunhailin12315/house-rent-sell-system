package com.biye2026.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.system.domain.SysOperLog;
import com.biye2026.system.domain.dto.SysOperLogExcel;
import com.biye2026.system.domain.dto.SysOperLogQuery;
import com.biye2026.system.mapper.SysOperLogMapper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 操作日志服务：分页、落库、删除、清空、导出。
 */
@Service
public class SysOperLogService extends ServiceImpl<SysOperLogMapper, SysOperLog> {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public int insertOperLog(SysOperLog operLog) {
        return baseMapper.insert(operLog);
    }

    private LambdaQueryWrapper<SysOperLog> buildWrapper(SysOperLogQuery query) {
        LambdaQueryWrapper<SysOperLog> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getTitle())) {
                qw.like(SysOperLog::getTitle, query.getTitle());
            }
            if (StrUtil.isNotBlank(query.getBusinessType())) {
                qw.eq(SysOperLog::getBusinessType, query.getBusinessType());
            }
            if (StrUtil.isNotBlank(query.getOperName())) {
                qw.like(SysOperLog::getOperName, query.getOperName());
            }
            if (query.getStatus() != null) {
                qw.eq(SysOperLog::getStatus, query.getStatus());
            }
            if (StrUtil.isNotBlank(query.getBeginTime())) {
                qw.ge(SysOperLog::getOperTime, query.getBeginTime());
            }
            if (StrUtil.isNotBlank(query.getEndTime())) {
                qw.le(SysOperLog::getOperTime, query.getEndTime());
            }
        }
        qw.orderByDesc(SysOperLog::getOperTime);
        return qw;
    }

    public IPage<SysOperLog> selectOperLogPage(SysOperLogQuery query) {
        return this.page(PageUtil.initMpPage(query), buildWrapper(query));
    }

    /** Excel 导出（按查询条件全量） */
    public List<SysOperLogExcel> exportList(SysOperLogQuery query) {
        List<SysOperLog> logs = this.list(buildWrapper(query));
        List<SysOperLogExcel> result = new ArrayList<>();
        for (SysOperLog log : logs) {
            SysOperLogExcel e = new SysOperLogExcel();
            e.setTitle(log.getTitle());
            e.setBusinessTypeText(businessTypeText(log.getBusinessType()));
            e.setOperName(log.getOperName());
            e.setRequestMethod(log.getRequestMethod());
            e.setOperUrl(log.getOperUrl());
            e.setOperIp(log.getOperIp());
            e.setStatusText(Integer.valueOf(1).equals(log.getStatus()) ? "异常" : "正常");
            e.setCostTime(log.getCostTime());
            e.setOperTime(log.getOperTime() != null ? log.getOperTime().format(DT) : "");
            e.setErrorMsg(log.getErrorMsg());
            result.add(e);
        }
        return result;
    }

    private String businessTypeText(String businessType) {
        if (StrUtil.isBlank(businessType)) {
            return "";
        }
        try {
            return BusinessType.valueOf(businessType).getLabel();
        } catch (IllegalArgumentException ex) {
            return businessType;
        }
    }

    public int deleteOperLogByIds(Long[] operIds) {
        return baseMapper.deleteBatchIds(Arrays.asList(operIds));
    }

    public int cleanOperLog(int days) {
        return baseMapper.cleanOperLog(days);
    }
}