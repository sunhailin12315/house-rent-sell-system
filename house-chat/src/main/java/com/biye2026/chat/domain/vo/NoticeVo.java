package com.biye2026.chat.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务通知视图。
 */
@Data
public class NoticeVo implements Serializable {

    private Long id;
    private String title;
    private String content;
    private String bizType;
    private Long bizId;
    private Integer readFlag;
    private LocalDateTime createTime;
}
