package com.biye2026.listing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.listing.domain.HouseFavorite;
import com.biye2026.listing.domain.HouseLease;
import com.biye2026.listing.domain.HouseSell;
import com.biye2026.listing.domain.vo.PortalHouseVo;
import com.biye2026.listing.mapper.HouseFavoriteMapper;
import com.biye2026.listing.mapper.HouseLeaseMapper;
import com.biye2026.listing.mapper.HouseSellMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 房源收藏服务（仅登录态，无权限串；userId 恒取登录上下文，不信任前端）。
 * 物理删除 + DB 唯一键 uk_user_house 兜底；收藏幂等。
 */
@Service
public class HouseFavoriteService extends ServiceImpl<HouseFavoriteMapper, HouseFavorite> {

    @Autowired
    private HouseLeaseMapper leaseMapper;
    @Autowired
    private HouseSellMapper sellMapper;
    @Autowired
    private PortalHouseService portalHouseService;

    private LambdaQueryWrapper<HouseFavorite> owned(Long userId, String kind, Long houseId) {
        LambdaQueryWrapper<HouseFavorite> w = new LambdaQueryWrapper<>();
        w.eq(HouseFavorite::getUserId, userId);
        if (kind != null) {
            w.eq(HouseFavorite::getHouseKind, kind);
        }
        if (houseId != null) {
            w.eq(HouseFavorite::getHouseId, houseId);
        }
        return w;
    }

    /** 校验房源在 C 端可见（已上架且可租/可售） */
    private void checkVisible(String kind, Long houseId) {
        if ("lease".equals(kind)) {
            HouseLease h = leaseMapper.selectById(houseId);
            if (h == null || !Integer.valueOf(1).equals(h.getStatus()) || !Integer.valueOf(0).equals(h.getType())) {
                throw new BusinessException("房源不存在或已下架");
            }
        } else if ("sell".equals(kind)) {
            HouseSell h = sellMapper.selectById(houseId);
            if (h == null || !Integer.valueOf(1).equals(h.getStatus()) || !Integer.valueOf(0).equals(h.getType())) {
                throw new BusinessException("房源不存在或已下架");
            }
        } else {
            throw new BusinessException("房源类别仅支持 lease / sell");
        }
    }

    /** 收藏（幂等：已收藏直接返回） */
    @Transactional(rollbackFor = Exception.class)
    public void add(Long userId, String kind, Long houseId) {
        checkVisible(kind, houseId);
        if (this.count(owned(userId, kind, houseId)) > 0) {
            return;
        }
        HouseFavorite f = new HouseFavorite();
        f.setUserId(userId);
        f.setHouseKind(kind);
        f.setHouseId(houseId);
        f.setCreateTime(LocalDateTime.now());
        this.save(f);
    }

    /** 取消收藏（物理删除本人记录） */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, String kind, Long houseId) {
        this.remove(owned(userId, kind, houseId));
    }

    /** 是否已收藏（详情页心形按钮状态） */
    public boolean check(Long userId, String kind, Long houseId) {
        return this.count(owned(userId, kind, houseId)) > 0;
    }

    /** 我的收藏（分页）：复用门户 VO + 收藏时间；物理删除的房源跳过 */
    public PageResult<PortalHouseVo> list(Long userId, String kind, PageQuery query) {
        IPage<HouseFavorite> page = this.page(query.toPage(), owned(userId, kind, null)
                .orderByDesc(HouseFavorite::getCreateTime).orderByDesc(HouseFavorite::getId));
        List<PortalHouseVo> records = new ArrayList<>();
        for (HouseFavorite f : page.getRecords()) {
            PortalHouseVo vo = portalHouseService.voOf(f.getHouseKind(), f.getHouseId());
            if (vo == null) {
                continue;
            }
            vo.setFavoritedTime(f.getCreateTime());
            records.add(vo);
        }
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }
}