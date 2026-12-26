package com.biye2026.order.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 预约看房实体（对应 appointment 表，论文摘要/展望承诺但正文未实现，作为差异化功能补齐）。
 * 状态：0待处理 1已确认 2已完成 3已取消。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("appointment")
public class Appointment extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 房源ID */
    private Long houseId;

    /** 房源类别：lease/sell */
    private String houseKind;

    /** 预约会员ID */
    private Long userId;

    /** 跟进经纪人ID（取房源 seller_id） */
    private Long agentId;

    /** 预约看房时间 */
    private LocalDateTime appointTime;

    /** 状态：0待处理 1已确认 2已完成 3已取消 */
    private Integer status;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactMobile;

    /** 备注 */
    private String remark;

    /** 房源地址（联查回显，非持久化字段） */
    @TableField(exist = false)
    private String houseAddress;
}