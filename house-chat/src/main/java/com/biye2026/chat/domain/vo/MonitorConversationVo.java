package com.biye2026.chat.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 聊天监管会话视图：展示双方用户与最后消息（管理员只读）。
 */
@Data
public class MonitorConversationVo implements Serializable {

    private Long id;
    private Long firstUserId;
    private String firstNickname;
    private Long secondUserId;
    private String secondNickname;
    private Long houseId;
    private String houseKind;
    private String lastMessage;
    private LocalDateTime lastMsgTime;
    private Long messageCount;
}
