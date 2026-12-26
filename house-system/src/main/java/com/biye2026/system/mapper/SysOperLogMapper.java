package com.biye2026.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.system.domain.SysOperLog;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 操作日志 Mapper。
 */
@Mapper
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {

    /** 清空指定天数之前的日志 */
    @Delete("DELETE FROM sys_oper_log WHERE oper_time < DATE_SUB(NOW(), INTERVAL #{days} DAY)")
    int cleanOperLog(@Param("days") int days);
}