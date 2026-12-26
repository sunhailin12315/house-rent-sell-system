package com.biye2026.listing.domain.vo;

import lombok.Data;

/**
 * C 端门户联系方式 VO（仅登录态接口返回）：卖方 userId（供发起在线聊天）+ 完整手机号。
 */
@Data
public class PortalContactVo {

    /** 卖方用户ID（房源 seller_id） */
    private Long sellerUserId;

    /** 卖方姓名 */
    private String sellerName;

    /** 完整手机号（登录后可见） */
    private String mobile;
}