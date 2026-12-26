package com.biye2026.chat.controller;

import com.biye2026.chat.domain.vo.NoticeVo;
import com.biye2026.chat.service.NoticeService;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.security.utils.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 业务通知中心：登录态即可访问，列表补齐离线通知，铃铛未读计数。
 */
@RestController
@RequestMapping("/notice")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping("/list")
    public Result<PageResult<NoticeVo>> list(@RequestParam(required = false) Integer readFlag,
                                             PageQuery query) {
        return Result.success(noticeService.listNotices(SecurityUtils.getUserId(), readFlag, query));
    }

    @GetMapping("/unreadCount")
    public Result<Map<String, Long>> unreadCount() {
        return Result.success(Map.of("count", noticeService.unreadCount(SecurityUtils.getUserId())));
    }

    @PutMapping("/read/{id}")
    @Log(title = "消息通知", businessType = BusinessType.UPDATE)
    public Result<Void> read(@PathVariable Long id) {
        noticeService.readNotice(SecurityUtils.getUserId(), id);
        return Result.success();
    }

    @PutMapping("/readAll")
    @Log(title = "消息通知", businessType = BusinessType.UPDATE)
    public Result<Void> readAll() {
        noticeService.readAll(SecurityUtils.getUserId());
        return Result.success();
    }
}
