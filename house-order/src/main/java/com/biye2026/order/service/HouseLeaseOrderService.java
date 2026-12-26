package com.biye2026.order.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.event.OrderAuditedEvent;
import com.biye2026.common.event.OrderPaidEvent;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.order.domain.HouseLeaseOrder;
import com.biye2026.order.domain.PayRecord;
import com.biye2026.order.domain.dto.HouseLeaseOrderQuery;
import com.biye2026.order.domain.dto.LeaseOrderCreateDto;
import com.biye2026.order.domain.dto.LeaseOrderExcel;
import com.biye2026.order.mapper.HouseLeaseOrderMapper;
import com.biye2026.order.utils.OrderNoUtil;
import com.biye2026.listing.domain.HouseLease;
import com.biye2026.listing.service.HouseLeaseService;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 租房订单服务：下单（房源快照）、审核、支付（模拟 + 流水 + 标记已租）、取消、完成、删除、导出。
 * 状态机：0待审核 → 1审核通过待支付 → 3已支付 → 4已完成；0 → 2审核拒绝；0/1 → 5已取消。
 * 数据范围：会员只看本人订单；经纪人只看名下房源（seller_id）订单；管理员全部。
 */
@Service
public class HouseLeaseOrderService extends ServiceImpl<HouseLeaseOrderMapper, HouseLeaseOrder> {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private HouseLeaseService leaseService;
    @Autowired
    private PayRecordService payRecordService;
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    /** 卖方侧员工：管理员/经纪人/房主（数据范围 = 名下房源产生的订单） */
    private boolean isStaff() {
        LoginUser lu = SecurityUtils.getLoginUser();
        return lu != null && (Boolean.TRUE.equals(lu.getAdmin())
                || (lu.getRoles() != null
                    && (lu.getRoles().contains("AGENT") || lu.getRoles().contains("OWNER"))));
    }

    /** 卖方侧校验：非管理员只能审核/完成自己房源的订单 */
    private void checkSellerSide(Long sellerId) {
        if (isAdmin()) {
            return;
        }
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu == null || !lu.getUserId().equals(sellerId)) {
            throw new BusinessException("只能审核/完成自己房源的订单");
        }
    }

    private boolean isAdmin() {
        LoginUser lu = SecurityUtils.getLoginUser();
        return lu != null && Boolean.TRUE.equals(lu.getAdmin());
    }

    /** 数据范围条件：会员限本人、经纪人限名下房源、管理员不限 */
    private void applyScope(LambdaQueryWrapper<HouseLeaseOrder> qw) {
        if (isAdmin()) {
            return;
        }
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu == null) {
            throw new BusinessException("未登录");
        }
        if (isStaff()) {
            qw.eq(HouseLeaseOrder::getSellerId, lu.getUserId());
        } else {
            qw.eq(HouseLeaseOrder::getUserId, lu.getUserId());
        }
    }

    private LambdaQueryWrapper<HouseLeaseOrder> buildWrapper(HouseLeaseOrderQuery query) {
        LambdaQueryWrapper<HouseLeaseOrder> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getOrderNo())) {
                qw.like(HouseLeaseOrder::getOrderNo, query.getOrderNo());
            }
            if (query.getHouseId() != null) {
                qw.eq(HouseLeaseOrder::getHouseId, query.getHouseId());
            }
            if (query.getStatus() != null) {
                qw.eq(HouseLeaseOrder::getStatus, query.getStatus());
            }
            if (query.getPayStatus() != null) {
                qw.eq(HouseLeaseOrder::getPayStatus, query.getPayStatus());
            }
            if (StrUtil.isNotBlank(query.getUserName())) {
                qw.like(HouseLeaseOrder::getUserName, query.getUserName());
            }
            if (StrUtil.isNotBlank(query.getBeginTime())) {
                qw.ge(HouseLeaseOrder::getCreateTime, query.getBeginTime());
            }
            if (StrUtil.isNotBlank(query.getEndTime())) {
                qw.le(HouseLeaseOrder::getCreateTime, query.getEndTime());
            }
        }
        applyScope(qw);
        qw.orderByDesc(HouseLeaseOrder::getCreateTime).orderByDesc(HouseLeaseOrder::getId);
        return qw;
    }

    public IPage<HouseLeaseOrder> selectOrderPage(HouseLeaseOrderQuery query) {
        return this.page(PageUtil.initMpPage(query), buildWrapper(query));
    }

    /** 详情（带数据范围校验） */
    public HouseLeaseOrder selectOrderById(Long id) {
        HouseLeaseOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        checkVisible(order.getUserId(), order.getSellerId());
        return order;
    }

    private void checkVisible(Long userId, Long sellerId) {
        if (isAdmin()) {
            return;
        }
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu == null) {
            throw new BusinessException("未登录");
        }
        if (isStaff()) {
            if (!lu.getUserId().equals(sellerId)) {
                throw new BusinessException("无权查看该订单");
            }
        } else if (!lu.getUserId().equals(userId)) {
            throw new BusinessException("无权查看该订单");
        }
    }

    /** 会员下单：校验房源可租 → 快照 → 生成待审核订单 */
    @Transactional(rollbackFor = Exception.class)
    public HouseLeaseOrder createOrder(LeaseOrderCreateDto dto) {
        HouseLease house = leaseService.getById(dto.getHouseId());
        if (house == null) {
            throw new BusinessException("房源不存在");
        }
        if (!Integer.valueOf(1).equals(house.getStatus())) {
            throw new BusinessException("房源未上架，无法下单");
        }
        if (!Integer.valueOf(0).equals(house.getType())) {
            throw new BusinessException("该房源已租出");
        }
        if (dto.getLeaseStart() != null && dto.getLeaseEnd() != null
                && dto.getLeaseStart().isAfter(dto.getLeaseEnd())) {
            throw new BusinessException("租期开始不能晚于结束");
        }
        // 同一用户对该房源存在待处理订单（待审核/待支付）时不允许重复下单
        Long pending = baseMapper.selectCount(new LambdaQueryWrapper<HouseLeaseOrder>()
                .eq(HouseLeaseOrder::getHouseId, dto.getHouseId())
                .eq(HouseLeaseOrder::getUserId, SecurityUtils.getUserId())
                .in(HouseLeaseOrder::getStatus, 0, 1));
        if (pending != null && pending > 0) {
            throw new BusinessException("您对该房源已有待处理订单");
        }
        LoginUser lu = SecurityUtils.getLoginUser();
        HouseLeaseOrder order = new HouseLeaseOrder();
        order.setOrderNo(OrderNoUtil.next(OrderNoUtil.PREFIX_LEASE));
        order.setHouseId(house.getId());
        order.setCommunityId(house.getCommunityId());
        order.setAddress(house.getAddress());
        order.setHouseMoney(house.getHouseMoney());
        order.setHouseSize(house.getHouseSize());
        order.setHouseType(house.getHouseType());
        order.setLayout(house.getLayout());
        order.setSellerId(house.getSellerId());
        order.setUserId(lu.getUserId());
        order.setUserName(StrUtil.blankToDefault(dto.getUserName(), lu.getNickname()));
        order.setUserMobile(dto.getUserMobile());
        order.setUserMoney(dto.getUserMoney() != null ? dto.getUserMoney() : house.getHouseMoney());
        order.setLeaseStart(dto.getLeaseStart());
        order.setLeaseEnd(dto.getLeaseEnd());
        order.setUserRemark(dto.getUserRemark());
        order.setStatus(0);
        order.setPayStatus(0);
        baseMapper.insert(order);
        return order;
    }

    /** 审核（经纪人/管理员）：0 → 1(通过待支付) / 2(拒绝)；条件更新防并发重复审核 */
    @Transactional(rollbackFor = Exception.class)
    public void auditOrder(Long id, boolean pass, String auditRemark) {
        HouseLeaseOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        checkSellerSide(order.getSellerId());
        if (!Integer.valueOf(0).equals(order.getStatus())) {
            throw new BusinessException("仅待审核订单可审核");
        }
        HouseLeaseOrder update = new HouseLeaseOrder();
        update.setStatus(pass ? 1 : 2);
        update.setAuditRemark(auditRemark);
        update.setAuditorId(SecurityUtils.getUserId());
        int rows = baseMapper.update(update, new LambdaQueryWrapper<HouseLeaseOrder>()
                .eq(HouseLeaseOrder::getId, id)
                .eq(HouseLeaseOrder::getStatus, 0));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新后重试");
        }
        eventPublisher.publishEvent(new OrderAuditedEvent(
                "lease", id, order.getUserId(), order.getSellerId(), pass, auditRemark));
    }

    /** 支付（模拟）：本人订单、状态=1 才可支付；落支付流水 + 订单置已支付 + 房源条件更新为已租 */
    @Transactional(rollbackFor = Exception.class)
    public void payOrder(Long id) {
        HouseLeaseOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!isAdmin()) {
            LoginUser lu = SecurityUtils.getLoginUser();
            if (lu == null || !lu.getUserId().equals(order.getUserId())) {
                throw new BusinessException("只能支付本人的订单");
            }
        }
        if (!Integer.valueOf(1).equals(order.getStatus())) {
            throw new BusinessException("订单当前状态不允许支付（需审核通过）");
        }
        // 条件更新：仅当仍为待支付时置为已支付（防重复支付）
        HouseLeaseOrder update = new HouseLeaseOrder();
        update.setStatus(3);
        update.setPayStatus(1);
        update.setPayTime(LocalDateTime.now());
        int rows = baseMapper.update(update, new LambdaQueryWrapper<HouseLeaseOrder>()
                .eq(HouseLeaseOrder::getId, id)
                .eq(HouseLeaseOrder::getStatus, 1));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更（可能已支付），请刷新");
        }
        // 支付流水（模拟渠道）
        PayRecord record = new PayRecord();
        record.setOrderNo(order.getOrderNo());
        record.setOrderKind("lease");
        record.setAmount(order.getUserMoney() != null ? order.getUserMoney() : BigDecimal.ZERO);
        record.setChannel("MOCK");
        record.setTradeNo("MOCK" + order.getOrderNo() + System.currentTimeMillis());
        record.setStatus(1);
        record.setPayTime(LocalDateTime.now());
        payRecordService.save(record);
        // 房源标记已租（条件更新 type 0→1；返回 0 说明已被并发标记，忽略）
        leaseService.markRented(order.getHouseId());
        eventPublisher.publishEvent(new OrderPaidEvent(
                "lease", id, order.getUserId(), order.getSellerId(),
                order.getUserMoney() != null ? order.getUserMoney() : BigDecimal.ZERO));
    }

    /** 取消：本人（或管理员），状态 0/1 → 5 */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        HouseLeaseOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!isAdmin()) {
            LoginUser lu = SecurityUtils.getLoginUser();
            if (lu == null || !lu.getUserId().equals(order.getUserId())) {
                throw new BusinessException("只能取消本人的订单");
            }
        }
        if (!Integer.valueOf(0).equals(order.getStatus()) && !Integer.valueOf(1).equals(order.getStatus())) {
            throw new BusinessException("当前状态不可取消");
        }
        HouseLeaseOrder update = new HouseLeaseOrder();
        update.setStatus(5);
        int rows = baseMapper.update(update, new LambdaQueryWrapper<HouseLeaseOrder>()
                .eq(HouseLeaseOrder::getId, id)
                .in(HouseLeaseOrder::getStatus, 0, 1));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新");
        }
    }

    /** 完成（经纪人/管理员）：3 → 4 */
    @Transactional(rollbackFor = Exception.class)
    public void completeOrder(Long id) {
        HouseLeaseOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        checkSellerSide(order.getSellerId());
        if (!Integer.valueOf(3).equals(order.getStatus())) {
            throw new BusinessException("仅已支付订单可完成");
        }
        HouseLeaseOrder update = new HouseLeaseOrder();
        update.setStatus(4);
        int rows = baseMapper.update(update, new LambdaQueryWrapper<HouseLeaseOrder>()
                .eq(HouseLeaseOrder::getId, id)
                .eq(HouseLeaseOrder::getStatus, 3));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新");
        }
    }

    /** 删除（逻辑删除）：仅未支付链路订单（0/2/5）可删 */
    @Transactional(rollbackFor = Exception.class)
    public int deleteOrderByIds(Long[] ids) {
        for (Long id : ids) {
            HouseLeaseOrder order = this.getById(id);
            if (order == null) {
                continue;
            }
            Integer st = order.getStatus();
            if (st == null || !(st == 0 || st == 2 || st == 5)) {
                throw new BusinessException("订单 " + order.getOrderNo() + " 已支付或已完成，不允许删除");
            }
            baseMapper.deleteById(id);
        }
        return ids.length;
    }

    /** Excel 导出（带数据范围） */
    public List<LeaseOrderExcel> exportList(HouseLeaseOrderQuery query) {
        List<HouseLeaseOrder> orders = this.list(buildWrapper(query));
        List<LeaseOrderExcel> result = new ArrayList<>();
        for (HouseLeaseOrder o : orders) {
            LeaseOrderExcel e = new LeaseOrderExcel();
            e.setOrderNo(o.getOrderNo());
            e.setAddress(o.getAddress());
            e.setLayout(o.getLayout());
            e.setHouseMoney(o.getHouseMoney());
            e.setHouseSize(o.getHouseSize());
            e.setUserName(o.getUserName());
            e.setUserMobile(o.getUserMobile());
            e.setLeaseStart(o.getLeaseStart() != null ? o.getLeaseStart().format(D) : "");
            e.setLeaseEnd(o.getLeaseEnd() != null ? o.getLeaseEnd().format(D) : "");
            e.setUserMoney(o.getUserMoney());
            e.setStatusText(statusText(o.getStatus()));
            e.setPayStatusText(Integer.valueOf(1).equals(o.getPayStatus()) ? "已支付" : "未支付");
            e.setCreateTime(o.getCreateTime() != null ? o.getCreateTime().format(DT) : "");
            result.add(e);
        }
        return result;
    }

    public static String statusText(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "审核通过待支付";
            case 2 -> "审核拒绝";
            case 3 -> "已支付";
            case 4 -> "已完成";
            case 5 -> "已取消";
            default -> "未知";
        };
    }
}