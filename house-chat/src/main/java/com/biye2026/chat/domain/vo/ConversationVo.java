package com.biye2026.chat.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会话列表视图：带对方信息、最后消息与本人未读数。
 */
@Data
public class ConversationVo implements Serializable {

    private Long id;
    private Long otherUserId;
    private String otherNickname;
    private String otherAvatar;
    private String otherRole;
    private Long houseId;
    private String houseKind;
    private String lastMessage;
    private LocalDateTime lastMsgTime;
    private Long lastReadMessageId;
    /** 未读数：sender != me AND id > last_read_message_id */
    private Long unreadCount;
}
