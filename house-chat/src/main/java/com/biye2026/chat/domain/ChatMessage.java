package com.biye2026.chat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 聊天消息实体：撤回采用 recall_flag 保留原行；create_time 即发送时间。
 */
@Data
@TableName("chat_message")
public class ChatMessage implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long conversationId;

    private Long senderId;

    /** 消息类型：text/image/house */
    private String msgType;

    /** 文本明文 / 图片URL / 房源卡片JSON快照 */
    private String content;

    /** 撤回标记：0 正常，1 已撤回 */
    private Integer recallFlag = 0;

    private LocalDateTime createTime;

    private String createBy;
}
