package com.biye2026.chat.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.biye2026.chat.domain.ChatConversation;
import com.biye2026.chat.domain.ChatConversationUser;
import com.biye2026.chat.domain.ChatMessage;
import com.biye2026.chat.domain.dto.ConversationStartDto;
import com.biye2026.chat.domain.dto.MessageRecallDto;
import com.biye2026.chat.domain.dto.MessageSendDto;
import com.biye2026.chat.domain.vo.ConversationVo;
import com.biye2026.chat.domain.vo.HouseCard;
import com.biye2026.chat.domain.vo.HouseInfoVo;
import com.biye2026.chat.domain.vo.MessageVo;
import com.biye2026.chat.domain.vo.MonitorConversationVo;
import com.biye2026.chat.domain.vo.UserBriefVo;
import com.biye2026.chat.mapper.ChatConversationMapper;
import com.biye2026.chat.mapper.ChatConversationUserMapper;
import com.biye2026.chat.mapper.ChatMessageMapper;
import com.biye2026.chat.mapper.ChatReadMapper;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.utils.SecurityUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 在线聊天核心服务：会话建立/查询/隐藏、消息收发、撤回、已读回执与实时推送。
 */
@Service
public class ChatService {

    private final ChatConversationMapper conversationMapper;
    private final ChatConversationUserMapper conversationUserMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatReadMapper readMapper;
    private final SimpMessagingTemplate messagingTemplate;

    /** 消息撤回时间窗口（分钟），默认 2 分钟 */
    @Value("${chat.recall-window-minutes:2}")
    private int recallWindowMinutes;

    public ChatService(ChatConversationMapper conversationMapper,
                       ChatConversationUserMapper conversationUserMapper,
                       ChatMessageMapper messageMapper,
                       ChatReadMapper readMapper,
                       SimpMessagingTemplate messagingTemplate) {
        this.conversationMapper = conversationMapper;
        this.conversationUserMapper = conversationUserMapper;
        this.messageMapper = messageMapper;
        this.readMapper = readMapper;
        this.messagingTemplate = messagingTemplate;
    }

    /** 发起/获取会话（get-or-create），并发下靠 uk_pair 唯一键兜底 */
    @Transactional(rollbackFor = Exception.class)
    public ConversationVo startConversation(Long me, ConversationStartDto dto) {
        LoginUser meUser = SecurityUtils.getLoginUserStrict();
        if (Boolean.TRUE.equals(meUser.getAdmin()) || isAdminRole(meUser.getRoles())) {
            throw new BusinessException("管理员不支持发起在线聊天，请使用聊天监管");
        }
        if (dto == null || dto.getTarget() == null || Objects.equals(dto.getTarget(), me)) {
            throw new BusinessException("会话对象无效");
        }
        Long other = dto.getTarget();
        UserBriefVo otherUser = readMapper.getUserBrief(other);
        if (otherUser == null) {
            throw new BusinessException("会话对象不存在");
        }

        boolean iAmMember = isMemberRole(meUser.getRoles());
        Long houseId = null;
        String houseKind = null;
        if (iAmMember) {
            if (dto.getHouseId() == null || StrUtil.isBlank(dto.getHouseKind())) {
                throw new BusinessException("会员发起咨询必须指定房源");
            }
            if (!"AGENT".equals(otherUser.getUserType()) && !"OWNER".equals(otherUser.getUserType())) {
                throw new BusinessException("请选择房源卖方发起咨询");
            }
            HouseInfoVo house = getHouse(dto.getHouseKind(), dto.getHouseId());
            if (house == null || !Integer.valueOf(1).equals(house.getStatus())) {
                throw new BusinessException("房源不存在或已下架");
            }
            if (!Objects.equals(house.getSellerId(), other)) {
                throw new BusinessException("会话对象与该房源卖方不一致");
            }
            houseId = house.getId();
            houseKind = dto.getHouseKind();
        } else {
            if (!"MEMBER".equals(otherUser.getUserType())) {
                throw new BusinessException("卖方仅可联系有业务往来的会员");
            }
            long low = Math.min(me, other);
            long high = Math.max(me, other);
            if (readMapper.hasBusinessRelation(me, other, low, high) == 0) {
                throw new BusinessException("仅可联系与该房源有订单、预约或既有会话的会员");
            }
            if (dto.getHouseId() != null && StrUtil.isNotBlank(dto.getHouseKind())) {
                HouseInfoVo house = getHouse(dto.getHouseKind(), dto.getHouseId());
                if (house != null && Objects.equals(house.getSellerId(), me)) {
                    houseId = house.getId();
                    houseKind = dto.getHouseKind();
                }
            }
        }

        long low = Math.min(me, other);
        long high = Math.max(me, other);
        ChatConversation conversation = findPair(low, high);
        if (conversation == null) {
            conversation = new ChatConversation();
            conversation.setUserLowId(low);
            conversation.setUserHighId(high);
            conversation.setHouseId(houseId);
            conversation.setHouseKind(houseKind);
            conversation.setLastMessage("");
            try {
                conversationMapper.insert(conversation);
                insertMember(conversation.getId(), me);
                insertMember(conversation.getId(), other);
            } catch (DuplicateKeyException e) {
                // 并发发起：唯一键兜底，重查既有会话
                conversation = findPair(low, high);
                if (conversation == null) {
                    throw e;
                }
            }
        }
        // 再次发起同一会话时取消自己侧隐藏并复用
        restoreHidden(conversation.getId(), me);
        return toConversationVo(conversation, me);
    }

    /** 本人会话列表（排除自己隐藏的会话，按最后消息时间倒序） */
    public List<ConversationVo> listConversations(Long me) {
        List<ChatConversationUser> members = conversationUserMapper.selectList(
                Wrappers.<ChatConversationUser>lambdaQuery()
                        .eq(ChatConversationUser::getUserId, me)
                        .eq(ChatConversationUser::getHiddenFlag, 0));
        if (members.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = members.stream().map(ChatConversationUser::getConversationId).toList();
        List<ChatConversation> conversations = conversationMapper.selectList(
                Wrappers.<ChatConversation>lambdaQuery().in(ChatConversation::getId, ids));
        Map<Long, ChatConversationUser> memberMap = new HashMap<>();
        members.forEach(m -> memberMap.put(m.getConversationId(), m));
        List<ConversationVo> result = new ArrayList<>();
        for (ChatConversation c : conversations) {
            ChatConversationUser mine = memberMap.get(c.getId());
            if (mine == null) {
                continue;
            }
            result.add(toConversationVo(c, me, mine));
        }
        result.sort(Comparator.comparing(ConversationVo::getLastMsgTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    /** 会话历史消息倒序分页，带撤回标记与已读状态 */
    public PageResult<MessageVo> listMessages(Long me, Long conversationId, PageQuery query) {
        ChatConversationUser mine = requireMember(conversationId, me);
        Long latest = messageMapper.getLatestMessageId(conversationId);
        ChatConversationUser other = conversationUserMapper.selectOne(
                Wrappers.<ChatConversationUser>lambdaQuery()
                        .eq(ChatConversationUser::getConversationId, conversationId)
                        .ne(ChatConversationUser::getUserId, me)
                        .last("LIMIT 1"));
        long otherReadWater = other == null || other.getLastReadMessageId() == null
                ? 0L : other.getLastReadMessageId();
        Page<ChatMessage> page = messageMapper.selectPage(query.toPage(),
                Wrappers.<ChatMessage>lambdaQuery()
                        .eq(ChatMessage::getConversationId, conversationId)
                        .orderByDesc(ChatMessage::getId));
        Map<Long, UserBriefVo> userCache = new HashMap<>();
        List<MessageVo> records = new ArrayList<>();
        for (ChatMessage msg : page.getRecords()) {
            records.add(toMessageVo(msg, me, otherReadWater, userCache));
        }
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /** 仅隐藏自己一侧的会话（对方不受影响） */
    @Transactional(rollbackFor = Exception.class)
    public void hideConversation(Long me, Long conversationId) {
        requireMember(conversationId, me);
        ChatConversationUser mine = conversationUserMapper.selectOne(
                Wrappers.<ChatConversationUser>lambdaQuery()
                        .eq(ChatConversationUser::getConversationId, conversationId)
                        .eq(ChatConversationUser::getUserId, me)
                        .last("LIMIT 1"));
        mine.setHiddenFlag(1);
        conversationUserMapper.updateById(mine);
    }

    /** 会话级已读水位推进，并给对方推送已读帧 */
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long me, Long conversationId) {
        ChatConversationUser mine = requireMember(conversationId, me);
        Long latest = messageMapper.getLatestMessageId(conversationId);
        if (latest != null && (mine.getLastReadMessageId() == null || latest > mine.getLastReadMessageId())) {
            mine.setLastReadMessageId(latest);
            conversationUserMapper.updateById(mine);
        }
        ChatConversationUser other = conversationUserMapper.selectOne(
                Wrappers.<ChatConversationUser>lambdaQuery()
                        .eq(ChatConversationUser::getConversationId, conversationId)
                        .ne(ChatConversationUser::getUserId, me)
                        .last("LIMIT 1"));
        if (other == null) {
            return;
        }
        UserBriefVo reader = readMapper.getUserBrief(me);
        UserBriefVo recipient = readMapper.getUserBrief(other.getUserId());
        if (recipient == null) {
            return;
        }
        Map<String, Object> frame = new HashMap<>();
        frame.put("conversationId", conversationId);
        frame.put("readerId", me);
        frame.put("readerNickname", reader == null ? "" : reader.getNickname());
        frame.put("lastReadMessageId", latest == null ? 0L : latest);
        messagingTemplate.convertAndSendToUser(recipient.getUsername(), "/queue/read", frame);
    }

    /** STOMP 发送消息：成员校验即权限，落库后推送双方所有连接 */
    @Transactional(rollbackFor = Exception.class)
    public MessageVo sendMessage(LoginUser sender, MessageSendDto dto) {
        if (dto == null || dto.getConversationId() == null) {
            throw new BusinessException("会话ID不能为空");
        }
        Long me = sender.getUserId();
        requireMember(dto.getConversationId(), me);
        String msgType = dto.getMsgType();
        if (!"text".equals(msgType) && !"image".equals(msgType) && !"house".equals(msgType)) {
            throw new BusinessException("不支持的消息类型");
        }
        String content;
        String summary;
        if ("text".equals(msgType)) {
            if (StrUtil.isBlank(dto.getContent())) {
                throw new BusinessException("消息内容不能为空");
            }
            content = dto.getContent();
            if (content.length() > 2000) {
                throw new BusinessException("文本消息不能超过 2000 字");
            }
            summary = content;
        } else if ("image".equals(msgType)) {
            if (StrUtil.isBlank(dto.getContent())) {
                throw new BusinessException("图片地址不能为空");
            }
            content = dto.getContent().trim();
            summary = "[图片]";
        } else {
            HouseCard card = buildHouseCard(sender, dto);
            content = JSONUtil.toJsonStr(card);
            summary = "[房源卡片] " + card.getAddress();
        }
        if (summary.length() > 500) {
            summary = summary.substring(0, 500);
        }

        LocalDateTime now = LocalDateTime.now();
        ChatMessage msg = new ChatMessage();
        msg.setConversationId(dto.getConversationId());
        msg.setSenderId(me);
        msg.setMsgType(msgType);
        msg.setContent(content);
        msg.setRecallFlag(0);
        msg.setCreateTime(now);
        msg.setCreateBy(sender.getUsername());
        messageMapper.insert(msg);

        ChatConversation conversation = conversationMapper.selectById(dto.getConversationId());
        conversation.setLastMessage(summary);
        conversation.setLastMsgTime(now);
        conversationMapper.updateById(conversation);

        MessageVo vo = toMessageVo(msg, me, 0L, new HashMap<>());
        vo.setSenderNickname(sender.getNickname());
        vo.setSenderAvatar(sender.getAvatar());
        vo.setReadFlag(false);
        pushToBoth(conversation, "/queue/messages", vo);
        return vo;
    }

    /** STOMP 撤回消息：本人 + 2 分钟窗口强校验 */
    @Transactional(rollbackFor = Exception.class)
    public void recallMessage(LoginUser sender, MessageRecallDto dto) {
        if (dto == null || dto.getMessageId() == null) {
            throw new BusinessException("消息ID不能为空");
        }
        ChatMessage msg = messageMapper.selectById(dto.getMessageId());
        if (msg == null) {
            throw new BusinessException("消息不存在");
        }
        if (!Objects.equals(msg.getSenderId(), sender.getUserId())) {
            throw new BusinessException("只能撤回自己发送的消息");
        }
        if (Integer.valueOf(1).equals(msg.getRecallFlag())) {
            throw new BusinessException("消息已撤回");
        }
        long elapsed = Duration.between(msg.getCreateTime(), LocalDateTime.now()).toMinutes();
        if (elapsed > recallWindowMinutes) {
            throw new BusinessException("超过 " + recallWindowMinutes + " 分钟，无法撤回");
        }
        msg.setRecallFlag(1);
        messageMapper.updateById(msg);

        ChatConversation conversation = conversationMapper.selectById(msg.getConversationId());
        if (conversation != null) {
            conversation.setLastMessage("[撤回了一条消息]");
            conversation.setLastMsgTime(msg.getCreateTime());
            conversationMapper.updateById(conversation);
        }
        Map<String, Object> frame = new HashMap<>();
        frame.put("messageId", msg.getId());
        frame.put("conversationId", msg.getConversationId());
        frame.put("operatorId", sender.getUserId());
        frame.put("recallTime", LocalDateTime.now());
        pushToBoth(conversation, "/queue/recall", frame);
    }

    /** 卖方列出自己名下已上架房源（用于房源卡片选择器） */
    public List<HouseInfoVo> listSellerHouses(Long sellerId, String houseKind) {
        List<HouseInfoVo> all = new ArrayList<>();
        if (StrUtil.isBlank(houseKind) || "lease".equals(houseKind)) {
            readMapper.listSellerLeaseHouses(sellerId).forEach(h -> {
                h.setHouseKind("lease");
                all.add(h);
            });
        }
        if (StrUtil.isBlank(houseKind) || "sell".equals(houseKind)) {
            readMapper.listSellerSellHouses(sellerId).forEach(h -> {
                h.setHouseKind("sell");
                all.add(h);
            });
        }
        return all;
    }

    /** 房源卡片点击时查询实时状态 */
    public HouseInfoVo getHouseStatus(String houseKind, Long houseId) {
        return getHouse(houseKind, houseId);
    }

    // ---------------- 监管（只读，管理员权限由 Controller 校验） ----------------

    public PageResult<MonitorConversationVo> monitorConversations(PageQuery query) {
        Page<ChatConversation> page = conversationMapper.selectPage(query.toPage(),
                Wrappers.<ChatConversation>lambdaQuery().orderByDesc(ChatConversation::getLastMsgTime));
        List<MonitorConversationVo> records = new ArrayList<>();
        for (ChatConversation c : page.getRecords()) {
            MonitorConversationVo vo = new MonitorConversationVo();
            vo.setId(c.getId());
            vo.setFirstUserId(c.getUserLowId());
            vo.setSecondUserId(c.getUserHighId());
            UserBriefVo first = readMapper.getUserBrief(c.getUserLowId());
            UserBriefVo second = readMapper.getUserBrief(c.getUserHighId());
            vo.setFirstNickname(first == null ? "" : first.getNickname());
            vo.setSecondNickname(second == null ? "" : second.getNickname());
            vo.setHouseId(c.getHouseId());
            vo.setHouseKind(c.getHouseKind());
            vo.setLastMessage(c.getLastMessage());
            vo.setLastMsgTime(c.getLastMsgTime());
            vo.setMessageCount(messageMapper.selectCount(
                    Wrappers.<ChatMessage>lambdaQuery().eq(ChatMessage::getConversationId, c.getId())));
            records.add(vo);
        }
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<MessageVo> monitorMessages(Long conversationId, PageQuery query) {
        Page<ChatMessage> page = messageMapper.selectPage(query.toPage(),
                Wrappers.<ChatMessage>lambdaQuery()
                        .eq(ChatMessage::getConversationId, conversationId)
                        .orderByDesc(ChatMessage::getId));
        Map<Long, UserBriefVo> userCache = new HashMap<>();
        List<MessageVo> records = page.getRecords().stream()
                .map(m -> toMessageVo(m, null, Long.MAX_VALUE, userCache))
                .toList();
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    // ---------------- 内部方法 ----------------

    private HouseCard buildHouseCard(LoginUser sender, MessageSendDto dto) {
        if (dto.getHouseId() == null || StrUtil.isBlank(dto.getHouseKind())) {
            throw new BusinessException("发送房源卡片必须指定房源");
        }
        ChatConversation conversation = conversationMapper.selectById(dto.getConversationId());
        if (conversation == null) {
            throw new BusinessException("会话不存在");
        }
        HouseInfoVo house = getHouse(dto.getHouseKind(), dto.getHouseId());
        if (house == null) {
            throw new BusinessException("房源不存在");
        }
        boolean iAmMember = isMemberRole(sender.getRoles());
        if (iAmMember) {
            // 会员只能发本会话关联房源
            if (!Objects.equals(conversation.getHouseId(), house.getId())
                    || !Objects.equals(conversation.getHouseKind(), dto.getHouseKind())) {
                throw new BusinessException("会员仅可发送本会话关联房源的卡片");
            }
        } else {
            // 卖方可从自己名下已上架房源中选择推荐
            if (!Objects.equals(house.getSellerId(), sender.getUserId())) {
                throw new BusinessException("仅可推荐自己名下的房源");
            }
            if (!Integer.valueOf(1).equals(house.getStatus())) {
                throw new BusinessException("仅可推荐已上架房源");
            }
        }
        HouseCard card = new HouseCard();
        card.setHouseId(house.getId());
        card.setHouseKind(dto.getHouseKind());
        card.setAddress(house.getAddress());
        card.setPrice(house.getPrice());
        card.setLayout(house.getLayout());
        card.setHouseSize(house.getHouseSize());
        card.setImageUrl(house.getImageUrl());
        card.setStatus(house.getStatus());
        return card;
    }

    private HouseInfoVo getHouse(String houseKind, Long houseId) {
        if ("lease".equals(houseKind)) {
            return readMapper.getLeaseHouse(houseId);
        }
        if ("sell".equals(houseKind)) {
            return readMapper.getSellHouse(houseId);
        }
        throw new BusinessException("房源类别无效");
    }

    private ChatConversation findPair(long low, long high) {
        return conversationMapper.selectOne(
                Wrappers.<ChatConversation>lambdaQuery()
                        .eq(ChatConversation::getUserLowId, low)
                        .eq(ChatConversation::getUserHighId, high)
                        .last("LIMIT 1"));
    }

    private void insertMember(Long conversationId, Long userId) {
        ChatConversationUser member = new ChatConversationUser();
        member.setConversationId(conversationId);
        member.setUserId(userId);
        member.setLastReadMessageId(0L);
        member.setHiddenFlag(0);
        conversationUserMapper.insert(member);
    }

    private void restoreHidden(Long conversationId, Long userId) {
        ChatConversationUser mine = conversationUserMapper.selectOne(
                Wrappers.<ChatConversationUser>lambdaQuery()
                        .eq(ChatConversationUser::getConversationId, conversationId)
                        .eq(ChatConversationUser::getUserId, userId)
                        .last("LIMIT 1"));
        if (mine != null && Integer.valueOf(1).equals(mine.getHiddenFlag())) {
            mine.setHiddenFlag(0);
            conversationUserMapper.updateById(mine);
        }
    }

    private ChatConversationUser requireMember(Long conversationId, Long userId) {
        ChatConversationUser member = conversationUserMapper.selectOne(
                Wrappers.<ChatConversationUser>lambdaQuery()
                        .eq(ChatConversationUser::getConversationId, conversationId)
                        .eq(ChatConversationUser::getUserId, userId)
                        .last("LIMIT 1"));
        if (member == null) {
            throw new BusinessException("无权访问该会话");
        }
        return member;
    }

    private ConversationVo toConversationVo(ChatConversation c, Long me) {
        ChatConversationUser mine = conversationUserMapper.selectOne(
                Wrappers.<ChatConversationUser>lambdaQuery()
                        .eq(ChatConversationUser::getConversationId, c.getId())
                        .eq(ChatConversationUser::getUserId, me)
                        .last("LIMIT 1"));
        return toConversationVo(c, me, mine);
    }

    private ConversationVo toConversationVo(ChatConversation c, Long me, ChatConversationUser mine) {
        ConversationVo vo = new ConversationVo();
        vo.setId(c.getId());
        Long otherId = Objects.equals(c.getUserLowId(), me) ? c.getUserHighId() : c.getUserLowId();
        vo.setOtherUserId(otherId);
        UserBriefVo other = readMapper.getUserBrief(otherId);
        if (other != null) {
            vo.setOtherNickname(other.getNickname());
            vo.setOtherAvatar(other.getAvatar());
            vo.setOtherRole(other.getUserType());
        }
        vo.setHouseId(c.getHouseId());
        vo.setHouseKind(c.getHouseKind());
        vo.setLastMessage(c.getLastMessage());
        vo.setLastMsgTime(c.getLastMsgTime());
        long water = mine == null || mine.getLastReadMessageId() == null ? 0L : mine.getLastReadMessageId();
        vo.setLastReadMessageId(water);
        vo.setUnreadCount(messageMapper.countUnread(c.getId(), me, water));
        return vo;
    }

    private MessageVo toMessageVo(ChatMessage msg, Long me, long otherReadWater,
                                  Map<Long, UserBriefVo> userCache) {
        MessageVo vo = new MessageVo();
        vo.setId(msg.getId());
        vo.setConversationId(msg.getConversationId());
        vo.setSenderId(msg.getSenderId());
        vo.setMsgType(msg.getMsgType());
        boolean recalled = Integer.valueOf(1).equals(msg.getRecallFlag());
        vo.setRecallFlag(msg.getRecallFlag());
        vo.setContent(recalled ? null : msg.getContent());
        vo.setCreateTime(msg.getCreateTime());
        if (me != null) {
            // 对照对方已读水位计算"已读回执"；对方已读水位可能大于当前会话消息
            vo.setReadFlag(Objects.equals(msg.getSenderId(), me) && msg.getId() <= otherReadWater);
        }
        UserBriefVo sender = userCache.computeIfAbsent(msg.getSenderId(), readMapper::getUserBrief);
        if (sender != null) {
            vo.setSenderNickname(sender.getNickname());
            vo.setSenderAvatar(sender.getAvatar());
        }
        return vo;
    }

    private void pushToBoth(ChatConversation conversation, String destination, Object payload) {
        if (conversation == null) {
            return;
        }
        Set<Long> userIds = Set.of(conversation.getUserLowId(), conversation.getUserHighId());
        for (Long userId : userIds) {
            UserBriefVo user = readMapper.getUserBrief(userId);
            if (user != null) {
                messagingTemplate.convertAndSendToUser(user.getUsername(), destination, payload);
            }
        }
    }

    private boolean isAdminRole(Set<String> roles) {
        return roles != null && roles.contains("ADMIN");
    }

    private boolean isMemberRole(Set<String> roles) {
        return roles != null && roles.contains("MEMBER");
    }
}
