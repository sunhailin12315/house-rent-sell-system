package com.biye2026.order.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.event.AppointmentCreatedEvent;
import com.biye2026.common.event.AppointmentProcessedEvent;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.listing.domain.HouseLease;
import com.biye2026.listing.domain.HouseSell;
import com.biye2026.listing.service.HouseLeaseService;
import com.biye2026.listing.service.HouseSellService;
import com.biye2026.order.domain.Appointment;
import com.biye2026.order.domain.dto.AppointmentCreateDto;
import com.biye2026.order.domain.dto.AppointmentQuery;
import com.biye2026.order.mapper.AppointmentMapper;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约看房服务（论文展望承诺的差异化功能）：会员预约 → 经纪人确认/完成/取消。
 * 状态：0待处理 1已确认 2已完成 3已取消。
 * 数据范围：会员只看本人预约；经纪人只看跟进单（agent_id）；管理员全部。
 */
@Service
public class AppointmentService extends ServiceImpl<AppointmentMapper, Appointment> {

    @Autowired
    private HouseLeaseService leaseService;
    @Autowired
    private HouseSellService sellService;
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    private boolean isAdmin() {
        LoginUser lu = SecurityUtils.getLoginUser();
        return lu != null && Boolean.TRUE.equals(lu.getAdmin());
    }

    /** 卖方侧员工：经纪人/房主（预约跟进范围 = 自己房源的预约） */
    private boolean isSellerSide() {
        LoginUser lu = SecurityUtils.getLoginUser();
        return lu != null && lu.getRoles() != null
                && (lu.getRoles().contains("AGENT") || lu.getRoles().contains("OWNER"));
    }

    /** 会员创建预约：房源须已上架；跟进经纪人自动取房源 seller_id */
    @Transactional(rollbackFor = Exception.class)
    public Appointment createAppointment(AppointmentCreateDto dto) {
        if (!"lease".equals(dto.getHouseKind()) && !"sell".equals(dto.getHouseKind())) {
            throw new BusinessException("房源类别只能是 lease 或 sell");
        }
        if (dto.getAppointTime() != null && dto.getAppointTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("预约时间不能早于当前时间");
        }
        Long sellerId = null;
        if ("lease".equals(dto.getHouseKind())) {
            HouseLease house = leaseService.getById(dto.getHouseId());
            if (house == null) {
                throw new BusinessException("房源不存在");
            }
            if (!Integer.valueOf(1).equals(house.getStatus())) {
                throw new BusinessException("房源未上架");
            }
            sellerId = house.getSellerId();
        } else {
            HouseSell house = sellService.getById(dto.getHouseId());
            if (house == null) {
                throw new BusinessException("房源不存在");
            }
            if (!Integer.valueOf(1).equals(house.getStatus())) {
                throw new BusinessException("房源未上架");
            }
            sellerId = house.getSellerId();
        }
        LoginUser lu = SecurityUtils.getLoginUser();
        Appointment ap = new Appointment();
        ap.setHouseId(dto.getHouseId());
        ap.setHouseKind(dto.getHouseKind());
        ap.setUserId(lu.getUserId());
        ap.setAgentId(sellerId);
        ap.setAppointTime(dto.getAppointTime());
        ap.setStatus(0);
        ap.setContactName(StrUtil.blankToDefault(dto.getContactName(), lu.getNickname()));
        ap.setContactMobile(dto.getContactMobile());
        ap.setRemark(dto.getRemark());
        baseMapper.insert(ap);
        eventPublisher.publishEvent(new AppointmentCreatedEvent(
                ap.getId(), ap.getUserId(), ap.getAgentId(),
                ap.getHouseId(), ap.getHouseKind(), ap.getAppointTime()));
        return ap;
    }

    public IPage<Appointment> selectAppointmentPage(AppointmentQuery query) {
        LambdaQueryWrapper<Appointment> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (query.getHouseId() != null) {
                qw.eq(Appointment::getHouseId, query.getHouseId());
            }
            if (StrUtil.isNotBlank(query.getHouseKind())) {
                qw.eq(Appointment::getHouseKind, query.getHouseKind());
            }
            if (query.getStatus() != null) {
                qw.eq(Appointment::getStatus, query.getStatus());
            }
            if (StrUtil.isNotBlank(query.getContactMobile())) {
                qw.like(Appointment::getContactMobile, query.getContactMobile());
            }
            if (StrUtil.isNotBlank(query.getBeginTime())) {
                qw.ge(Appointment::getAppointTime, query.getBeginTime());
            }
            if (StrUtil.isNotBlank(query.getEndTime())) {
                qw.le(Appointment::getAppointTime, query.getEndTime());
            }
        }
        // 数据范围
        if (!isAdmin()) {
            LoginUser lu = SecurityUtils.getLoginUser();
            if (lu == null) {
                throw new BusinessException("未登录");
            }
            if (isSellerSide()) {
                qw.eq(Appointment::getAgentId, lu.getUserId());
            } else {
                qw.eq(Appointment::getUserId, lu.getUserId());
            }
        }
        qw.orderByDesc(Appointment::getAppointTime).orderByDesc(Appointment::getId);
        IPage<Appointment> page = this.page(PageUtil.initMpPage(query), qw);
        // 回显房源地址（跨模块只读）
        for (Appointment ap : page.getRecords()) {
            ap.setHouseAddress("lease".equals(ap.getHouseKind())
                    ? baseMapper.selectLeaseAddress(ap.getHouseId())
                    : baseMapper.selectSellAddress(ap.getHouseId()));
        }
        return page;
    }

    public Appointment selectByIdScoped(Long id) {
        Appointment ap = this.getById(id);
        if (ap == null) {
            throw new BusinessException("预约不存在");
        }
        if (!isAdmin()) {
            LoginUser lu = SecurityUtils.getLoginUser();
            if (lu == null) {
                throw new BusinessException("未登录");
            }
            boolean mine = lu.getUserId().equals(ap.getUserId())
                    || (isSellerSide() && lu.getUserId().equals(ap.getAgentId()));
            if (!mine) {
                throw new BusinessException("无权查看该预约");
            }
        }
        ap.setHouseAddress("lease".equals(ap.getHouseKind())
                ? baseMapper.selectLeaseAddress(ap.getHouseId())
                : baseMapper.selectSellAddress(ap.getHouseId()));
        return ap;
    }

    /** 经纪人/管理员处理：0→{1确认,3取消}；1→{2完成,3取消} */
    @Transactional(rollbackFor = Exception.class)
    public void processAppointment(Long id, Integer targetStatus) {
        if (targetStatus == null || (targetStatus != 1 && targetStatus != 2 && targetStatus != 3)) {
            throw new BusinessException("目标状态只能是 1确认/2完成/3取消");
        }
        Appointment ap = this.getById(id);
        if (ap == null) {
            throw new BusinessException("预约不存在");
        }
        // 归属校验：非管理员只能处理自己房源（agent_id）的预约
        if (!isAdmin()) {
            LoginUser lu = SecurityUtils.getLoginUser();
            if (lu == null || !lu.getUserId().equals(ap.getAgentId())) {
                throw new BusinessException("只能处理自己房源的预约");
            }
        }
        Integer cur = ap.getStatus();
        boolean allowed = (cur != null && cur == 0 && (targetStatus == 1 || targetStatus == 3))
                || (cur != null && cur == 1 && (targetStatus == 2 || targetStatus == 3));
        if (!allowed) {
            throw new BusinessException("当前状态(0待处理/1已确认)不支持该操作");
        }
        Appointment update = new Appointment();
        update.setId(id);
        update.setStatus(targetStatus);
        baseMapper.updateById(update);
        eventPublisher.publishEvent(new AppointmentProcessedEvent(
                id, ap.getUserId(), ap.getAgentId(), targetStatus));
    }

    /** 会员取消本人预约：0/1 → 3 */
    @Transactional(rollbackFor = Exception.class)
    public void cancelAppointment(Long id) {
        Appointment ap = this.getById(id);
        if (ap == null) {
            throw new BusinessException("预约不存在");
        }
        if (!isAdmin()) {
            LoginUser lu = SecurityUtils.getLoginUser();
            if (lu == null || !lu.getUserId().equals(ap.getUserId())) {
                throw new BusinessException("只能取消本人的预约");
            }
        }
        if (!Integer.valueOf(0).equals(ap.getStatus()) && !Integer.valueOf(1).equals(ap.getStatus())) {
            throw new BusinessException("当前状态不可取消");
        }
        Appointment update = new Appointment();
        update.setId(id);
        update.setStatus(3);
        baseMapper.updateById(update);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteAppointmentByIds(Long[] ids) {
        for (Long id : ids) {
            if (this.getById(id) == null) {
                continue;
            }
            baseMapper.deleteById(id);
        }
        return ids.length;
    }
}