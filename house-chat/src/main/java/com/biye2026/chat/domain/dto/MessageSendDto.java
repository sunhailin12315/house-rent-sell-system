package com.biye2026.chat.domain.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * STOMP /app/chat.send 消息载荷。
 */
@Data
public class MessageSendDto implements Serializable {

    private Long conversationId;

    /** text / image / house */
    private String msgType;

    /** 文本明文 / 图片URL / 房源卡片JSON快照（house 时由服务端按 houseId 生成） */
    private String content;

    /** 房源卡片关联的房源ID（house 类型时必填，服务端生成快照） */
    private Long houseId;

    /** 房源类别：lease / sell */
    private String houseKind;
}
