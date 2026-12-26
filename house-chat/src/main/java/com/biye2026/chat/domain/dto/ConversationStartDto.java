package com.biye2026.chat.domain.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.io.Serializable;

/**
 * 发起/获取会话请求：会员按房源 seller 发起；卖方向有业务往来的会员发起。
 */
@Data
public class ConversationStartDto implements Serializable {

    /** 对方用户ID（前端 URL 参数名为 target） */
    @JsonAlias("targetUserId")
    private Long target;

    /** 发起关联房源ID（会员必填） */
    private Long houseId;

    /** 房源类别：lease/sell */
    private String houseKind;
}
