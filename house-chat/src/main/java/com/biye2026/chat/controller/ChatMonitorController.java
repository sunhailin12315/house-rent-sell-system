package com.biye2026.chat.controller;

import com.biye2026.chat.domain.vo.MessageVo;
import com.biye2026.chat.domain.vo.MonitorConversationVo;
import com.biye2026.chat.service.ChatService;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 聊天监管控制器：管理员只读查看全员会话与消息，不提供任何发送/撤回接口。
 */
@RestController
@RequestMapping("/chat/monitor")
@PreAuthorize("@ss.hasPermi('chat:monitor:list')")
public class ChatMonitorController {

    private final ChatService chatService;

    public ChatMonitorController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/conversations")
    public Result<PageResult<MonitorConversationVo>> conversations(PageQuery query) {
        return Result.success(chatService.monitorConversations(query));
    }

    @GetMapping("/messages")
    public Result<PageResult<MessageVo>> messages(@RequestParam Long conversationId, PageQuery query) {
        return Result.success(chatService.monitorMessages(conversationId, query));
    }
}
