package com.biye2026.chat.controller;

import com.biye2026.chat.domain.dto.ConversationStartDto;
import com.biye2026.chat.domain.dto.MessageReadDto;
import com.biye2026.chat.domain.dto.MessageRecallDto;
import com.biye2026.chat.domain.dto.MessageSendDto;
import com.biye2026.chat.domain.vo.ConversationVo;
import com.biye2026.chat.domain.vo.HouseInfoVo;
import com.biye2026.chat.domain.vo.MessageVo;
import com.biye2026.chat.service.ChatService;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.security.utils.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 在线聊天 REST 控制器：会话发起/列表/隐藏、历史消息、已读回执、房源卡片数据。
 */
@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /** 发起/获取会话（会员按房源卖方；卖方向有业务往来的会员） */
    @PostMapping("/conversation")
    @Log(title = "在线聊天", businessType = BusinessType.INSERT)
    @PreAuthorize("@ss.hasPermi('chat:conversation:add')")
    public Result<ConversationVo> startConversation(@RequestBody ConversationStartDto dto) {
        return Result.success(chatService.startConversation(SecurityUtils.getUserId(), dto));
    }

    /** 本人会话列表 */
    @GetMapping("/conversation/list")
    @PreAuthorize("@ss.hasPermi('chat:conversation:list')")
    public Result<List<ConversationVo>> conversationList() {
        return Result.success(chatService.listConversations(SecurityUtils.getUserId()));
    }

    /** 历史消息倒序分页 */
    @GetMapping("/message/list")
    @PreAuthorize("@ss.hasPermi('chat:conversation:list')")
    public Result<PageResult<MessageVo>> messageList(@RequestParam Long conversationId, PageQuery query) {
        return Result.success(chatService.listMessages(SecurityUtils.getUserId(), conversationId, query));
    }

    /** 仅隐藏自己一侧会话 */
    @PutMapping("/conversation/hide/{id}")
    @Log(title = "在线聊天", businessType = BusinessType.UPDATE)
    @PreAuthorize("@ss.hasPermi('chat:conversation:list')")
    public Result<Void> hideConversation(@PathVariable Long id) {
        chatService.hideConversation(SecurityUtils.getUserId(), id);
        return Result.success();
    }

    /** 标记会话已读并推送已读回执 */
    @PutMapping("/message/read")
    @Log(title = "在线聊天", businessType = BusinessType.UPDATE)
    @PreAuthorize("@ss.hasPermi('chat:conversation:list')")
    public Result<Void> markRead(@RequestBody MessageReadDto body) {
        chatService.markRead(SecurityUtils.getUserId(), body.getConversationId());
        return Result.success();
    }

    /**
     * REST 发送消息（不依赖 WebSocket 实时连接）。
     * 走 Spring Security 鉴权：令牌失效自然 401——这是发送侧「令牌失效即不可再发送」的服务端强制；
     * 与 STOMP /app/chat.send 共用 ChatService.sendMessage（成员校验、房源卡片权限、落库、推送对方），行为一致。
     */
    @PostMapping("/message/send")
    @Log(title = "在线聊天", businessType = BusinessType.INSERT)
    @PreAuthorize("@ss.hasPermi('chat:conversation:list')")
    public Result<MessageVo> sendMessage(@RequestBody MessageSendDto dto) {
        return Result.success(chatService.sendMessage(SecurityUtils.getLoginUserStrict(), dto));
    }

    /**
     * REST 撤回消息（不依赖 WebSocket 实时连接）。
     * 走 Spring Security 鉴权：令牌失效自然 401；
     * 与 STOMP /app/chat.recall 共用 ChatService.recallMessage（本人 + 2 分钟窗口强校验），行为一致。
     */
    @PutMapping("/message/recall")
    @Log(title = "在线聊天", businessType = BusinessType.UPDATE)
    @PreAuthorize("@ss.hasPermi('chat:conversation:list')")
    public Result<Void> recallMessage(@RequestBody MessageRecallDto dto) {
        chatService.recallMessage(SecurityUtils.getLoginUserStrict(), dto);
        return Result.success();
    }

    /** 卖方名下已上架房源（房源卡片选择器） */
    @GetMapping("/house/list")
    @PreAuthorize("@ss.hasPermi('chat:conversation:add')")
    public Result<List<HouseInfoVo>> sellerHouses(@RequestParam(required = false) String houseKind) {
        return Result.success(chatService.listSellerHouses(SecurityUtils.getUserId(), houseKind));
    }

    /** 房源实时状态（点击历史房源卡片时提示是否已下架） */
    @GetMapping("/house/status")
    public Result<HouseInfoVo> houseStatus(@RequestParam String houseKind, @RequestParam Long houseId) {
        return Result.success(chatService.getHouseStatus(houseKind, houseId));
    }
}
