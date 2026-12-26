package com.biye2026.chat.listener;

import com.biye2026.chat.service.NoticeService;
import com.biye2026.common.event.AppointmentCreatedEvent;
import com.biye2026.common.event.AppointmentProcessedEvent;
import com.biye2026.common.event.OrderAuditedEvent;
import com.biye2026.common.event.OrderPaidEvent;
import cn.hutool.core.util.StrUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

/**
 * 业务事件监听：按决策记录的触发点规则落库 sys_notice 并推送 STOMP。
 * AFTER_COMMIT 保证业务事务回滚时不产生通知；通知异常不影响主业务。
 */
@Component
public class BusinessNoticeListener {

    private static final Logger log = LoggerFactory.getLogger(BusinessNoticeListener.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final NoticeService noticeService;

    public BusinessNoticeListener(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    /** 审核通过/拒绝 → 会员 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderAudited(OrderAuditedEvent event) {
        String kind = "lease".equals(event.getOrderType()) ? "租房" : "售房";
        String content = event.isPass()
                ? "您的" + kind + "订单已审核通过，请及时完成支付。"
                : "您的" + kind + "订单审核未通过"
                + (StrUtil.isBlank(event.getAuditRemark()) ? "。" : "：" + event.getAuditRemark());
        safeCreate(event.getMemberId(), "订单审核结果", content, "order_audit", event.getOrderId());
    }

    /** 支付成功 → 卖方 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderPaid(OrderPaidEvent event) {
        String kind = "lease".equals(event.getOrderType()) ? "租房" : "售房";
        BigDecimal amount = event.getAmount() == null ? BigDecimal.ZERO : event.getAmount();
        String content = "会员已支付" + kind + "订单，金额 ¥" + amount.toPlainString() + "。";
        safeCreate(event.getSellerId(), "订单支付成功", content, "order_paid", event.getOrderId());
    }

    /** 新预约 → 卖方 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentCreated(AppointmentCreatedEvent event) {
        String time = event.getAppointTime() == null ? "待定" : event.getAppointTime().format(TIME_FMT);
        String content = "收到新的看房预约，预约时间：" + time + "。";
        safeCreate(event.getAgentId(), "新预约看房", content, "appointment_new", event.getAppointmentId());
    }

    /** 预约确认/完成/取消 → 会员 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentProcessed(AppointmentProcessedEvent event) {
        String statusText;
        if (Integer.valueOf(1).equals(event.getTargetStatus())) {
            statusText = "已确认";
        } else if (Integer.valueOf(2).equals(event.getTargetStatus())) {
            statusText = "已完成";
        } else if (Integer.valueOf(3).equals(event.getTargetStatus())) {
            statusText = "已取消";
        } else {
            statusText = "状态已更新";
        }
        safeCreate(event.getUserId(), "预约看房更新",
                "您的看房预约" + statusText + "。", "appointment_processed", event.getAppointmentId());
    }

    private void safeCreate(Long userId, String title, String content, String bizType, Long bizId) {
        if (userId == null) {
            return;
        }
        try {
            noticeService.createAndPush(userId, title, content, bizType, bizId);
        } catch (Exception e) {
            log.error("业务通知创建失败：userId={}, bizType={}, bizId={}", userId, bizType, bizId, e);
        }
    }
}
