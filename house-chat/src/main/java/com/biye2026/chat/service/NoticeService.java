package com.biye2026.chat.service;

import com.biye2026.chat.domain.SysNotice;
import com.biye2026.chat.domain.vo.NoticeVo;
import com.biye2026.chat.domain.vo.UserBriefVo;
import com.biye2026.chat.mapper.ChatReadMapper;
import com.biye2026.chat.mapper.SysNoticeMapper;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.ResultCode;
import com.biye2026.common.exception.BusinessException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 业务通知服务：落库 sys_notice 保证离线不丢，并实时推送到 /user/queue/notice。
 */
@Service
public class NoticeService {

    private final SysNoticeMapper noticeMapper;
    private final ChatReadMapper readMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public NoticeService(SysNoticeMapper noticeMapper, ChatReadMapper readMapper,
                         SimpMessagingTemplate messagingTemplate) {
        this.noticeMapper = noticeMapper;
        this.readMapper = readMapper;
        this.messagingTemplate = messagingTemplate;
    }

    /** 创建通知并向接收人在线连接推送 */
    @Transactional(rollbackFor = Exception.class)
    public NoticeVo createAndPush(Long userId, String title, String content,
                                  String bizType, Long bizId) {
        if (userId == null || readMapper.getUserBrief(userId) == null) {
            return null;
        }
        SysNotice notice = new SysNotice();
        notice.setUserId(userId);
        notice.setTitle(title);
        notice.setContent(content);
        notice.setBizType(bizType);
        notice.setBizId(bizId);
        notice.setReadFlag(0);
        notice.setCreateBy("system");
        notice.setCreateTime(LocalDateTime.now());
        noticeMapper.insert(notice);

        NoticeVo vo = toVo(notice);
        UserBriefVo user = readMapper.getUserBrief(userId);
        if (user != null) {
            messagingTemplate.convertAndSendToUser(user.getUsername(), "/queue/notice", vo);
        }
        return vo;
    }

    /** 分页查询本人通知（可按 readFlag 过滤） */
    public PageResult<NoticeVo> listNotices(Long userId, Integer readFlag, PageQuery query) {
        LambdaQueryWrapper<SysNotice> wrapper = Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getUserId, userId);
        if (readFlag != null) {
            wrapper.eq(SysNotice::getReadFlag, readFlag);
        }
        wrapper.orderByDesc(SysNotice::getId);
        Page<SysNotice> page = noticeMapper.selectPage(query.toPage(), wrapper);
        List<NoticeVo> records = new ArrayList<>();
        for (SysNotice notice : page.getRecords()) {
            records.add(toVo(notice));
        }
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /** 未读通知数（顶栏铃铛） */
    public Long unreadCount(Long userId) {
        return noticeMapper.selectCount(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getUserId, userId)
                .eq(SysNotice::getReadFlag, 0));
    }

    /** 单条标记已读（仅本人通知） */
    @Transactional(rollbackFor = Exception.class)
    public void readNotice(Long userId, Long noticeId) {
        SysNotice notice = noticeMapper.selectById(noticeId);
        if (notice == null || !notice.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "通知不存在");
        }
        if (Integer.valueOf(0).equals(notice.getReadFlag())) {
            notice.setReadFlag(1);
            noticeMapper.updateById(notice);
        }
    }

    /** 全部标记已读 */
    @Transactional(rollbackFor = Exception.class)
    public void readAll(Long userId) {
        SysNotice update = new SysNotice();
        update.setReadFlag(1);
        noticeMapper.update(update, Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getUserId, userId)
                .eq(SysNotice::getReadFlag, 0));
    }

    private NoticeVo toVo(SysNotice notice) {
        NoticeVo vo = new NoticeVo();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setContent(notice.getContent());
        vo.setBizType(notice.getBizType());
        vo.setBizId(notice.getBizId());
        vo.setReadFlag(notice.getReadFlag());
        vo.setCreateTime(notice.getCreateTime());
        return vo;
    }
}
