package com.biye2026.chat.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 消息视图：含撤回标记与对照对方已读水位计算的已读状态。
 */
@Data
public class MessageVo implements Serializable {

    private Long id;
    private Long conversationId;
    private Long senderId;
    private String senderNickname;
    private String senderAvatar;
    /** text / image / house */
    private String msgType;
    private String content;
    private Integer recallFlag;
    /** 是否已被对方已读（仅自己发出的消息有意义） */
    private Boolean readFlag;
    private LocalDateTime createTime;
}
