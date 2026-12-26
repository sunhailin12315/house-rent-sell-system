package com.biye2026.chat.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 标记会话已读请求。
 */
@Data
public class MessageReadDto implements Serializable {

    private Long conversationId;
}
