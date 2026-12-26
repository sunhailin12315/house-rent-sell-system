package com.biye2026.chat.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * STOMP /app/chat.recall 撤回载荷。
 */
@Data
public class MessageRecallDto implements Serializable {

    private Long messageId;
}
