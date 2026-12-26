package com.biye2026.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志实体（对应论文 @SystemLog 注解落库）。无审计/逻辑删除字段。
 */
@Data
@TableName("sys_oper_log")
public class SysOperLog implements Serializable {

    @TableId(value = "oper_id")
    private Long operId;

    /** 模块标题 */
    private String title;

    /** 业务类型 */
    private String businessType;

    /** 动作编码，如 USER-05（对应论文 doType） */
    private String doType;

    /** 方法名称 */
    private String method;

    /** 请求方式 */
    private String requestMethod;

    /** 操作人员 */
    private String operName;

    /** 请求URL */
    private String operUrl;

    /** 主机地址 */
    private String operIp;

    /** 请求参数 */
    private String operParam;

    /** 返回结果 */
    private String jsonResult;

    /** 状态：0正常 1异常 */
    private Integer status;

    /** 错误消息 */
    private String errorMsg;

    /** 消耗时间（毫秒） */
    private Long costTime;

    /** 操作时间 */
    private LocalDateTime operTime;
}