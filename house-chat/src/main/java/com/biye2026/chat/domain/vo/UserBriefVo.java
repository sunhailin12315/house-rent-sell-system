package com.biye2026.chat.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 跨模块只读用户简要视图（昵称/头像/角色）。
 */
@Data
public class UserBriefVo implements Serializable {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    /** MEMBER / AGENT / OWNER / ADMIN */
    private String userType;
}
