package com.biye2026.chat.domain;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 聊天会话实体。
 * 会话本体永不删除（不设 del_flag），双方用户 ID 规范化排序后由 uk_pair 保证全局唯一；
 * "删除会话"语义落在 chat_conversation_user.hidden_flag（按用户一侧隐藏）。
 */
@Data
@TableName("chat_conversation")
public class ChatConversation implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规范化较小用户ID */
    private Long userLowId;

    /** 规范化较大用户ID */
    private Long userHighId;

    /** 发起关联房源ID（可空） */
    private Long houseId;

    /** 发起关联房源类别：lease/sell（可空） */
    private String houseKind;

    /** 最后消息摘要 */
    private String lastMessage;

    /** 最后消息时间 */
    private LocalDateTime lastMsgTime;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
