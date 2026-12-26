package com.biye2026.listing.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.listing.domain.HouseSell;
import com.biye2026.listing.domain.dto.HouseSellExcel;
import com.biye2026.listing.domain.dto.HouseSellQuery;
import com.biye2026.listing.mapper.HouseSellMapper;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 售房房源服务：分页/详情/CRUD、Excel 导入导出、会员可见性控制。
 * 可见性：员工（ADMIN/AGENT）看全部；会员强制只看 status=1（已上架）。
 * "已售"标记由订单模块支付成功后调用 markSold 条件更新。
 */
@Service
public class HouseSellService extends ServiceImpl<HouseSellMapper, HouseSell> {

    @Autowired
    private HouseImageService imageService;

    /** 员工（管理员/经纪人）：房源全量视角 */
    private boolean isStaff() {
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu == null) {
            return false;
        }
        return Boolean.TRUE.equals(lu.getAdmin())
                || (lu.getRoles() != null && lu.getRoles().contains("AGENT"));
    }

    /** 房主（非管理员）：房源管理仅限本人发布 */
    private boolean isOwner() {
        LoginUser lu = SecurityUtils.getLoginUser();
        return lu != null && !Boolean.TRUE.equals(lu.getAdmin())
                && lu.getRoles() != null && lu.getRoles().contains("OWNER");
    }

    /** 房源写操作归属校验：员工不受限；房主/其他角色只能操作自己发布的房源 */
    private void checkManageable(Long sellerId) {
        if (isStaff()) {
            return;
        }
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu != null && lu.getUserId().equals(sellerId)) {
            return;
        }
        throw new BusinessException("只能管理自己发布的房源");
    }

    private LambdaQueryWrapper<HouseSell> buildWrapper(HouseSellQuery query) {
        LambdaQueryWrapper<HouseSell> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (query.getCommunityId() != null) {
                qw.eq(HouseSell::getCommunityId, query.getCommunityId());
            }
            if (StrUtil.isNotBlank(query.getAddress())) {
                qw.like(HouseSell::getAddress, query.getAddress());
            }
            if (StrUtil.isNotBlank(query.getHouseType())) {
                qw.eq(HouseSell::getHouseType, query.getHouseType());
            }
            if (StrUtil.isNotBlank(query.getLayout())) {
                qw.like(HouseSell::getLayout, query.getLayout());
            }
            if (StrUtil.isNotBlank(query.getDecoration())) {
                qw.eq(HouseSell::getDecoration, query.getDecoration());
            }
            if (StrUtil.isNotBlank(query.getOrientation())) {
                qw.eq(HouseSell::getOrientation, query.getOrientation());
            }
            if (query.getSellerId() != null) {
                qw.eq(HouseSell::getSellerId, query.getSellerId());
            }
            if (query.getMinHouseMoney() != null) {
                qw.ge(HouseSell::getHouseMoney, query.getMinHouseMoney());
            }
            if (query.getMaxHouseMoney() != null) {
                qw.le(HouseSell::getHouseMoney, query.getMaxHouseMoney());
            }
            if (isStaff()) {
                if (query.getStatus() != null) {
                    qw.eq(HouseSell::getStatus, query.getStatus());
                }
            } else if (isOwner()) {
                // 房主：自有房源（任意状态）+ 全网已上架房源
                Long selfId = SecurityUtils.getUserId();
                qw.and(w -> w.eq(HouseSell::getSellerId, selfId)
                        .or(x -> x.eq(HouseSell::getStatus, 1)));
                if (query.getStatus() != null) {
                    qw.eq(HouseSell::getStatus, query.getStatus());
                }
            } else {
                qw.eq(HouseSell::getStatus, 1);
            }
            if (query.getType() != null) {
                qw.eq(HouseSell::getType, query.getType());
            }
        }
        qw.orderByDesc(HouseSell::getCreateTime).orderByDesc(HouseSell::getId);
        return qw;
    }

    public IPage<HouseSell> selectHousePage(HouseSellQuery query) {
        IPage<HouseSell> page = this.page(PageUtil.initMpPage(query), buildWrapper(query));
        fillCommunityName(page.getRecords());
        return page;
    }

    public HouseSell selectHouseById(Long id) {
        HouseSell house = this.getById(id);
        if (house == null) {
            throw new BusinessException("房源不存在");
        }
        // 员工看全部；房主看自己发布的；会员仅可见已上架
        boolean visible = isStaff()
                || SecurityUtils.getUserId().equals(house.getSellerId())
                || Integer.valueOf(1).equals(house.getStatus());
        if (!visible) {
            throw new BusinessException("房源未上架");
        }
        house.setImageUrls(imageService.listByHouse(id, "sell")
                .stream().map(com.biye2026.listing.domain.HouseImage::getUrl).toList());
        house.setCommunityName(communityNameMap().get(house.getCommunityId()));
        return house;
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertHouse(HouseSell house) {
        if (house.getStatus() == null) {
            house.setStatus(1);
        }
        if (house.getType() == null) {
            house.setType(0);
        }
        if (house.getSellerId() == null) {
            house.setSellerId(SecurityUtils.getUserId());
        }
        return baseMapper.insert(house);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateHouse(HouseSell house) {
        HouseSell existing = this.getById(house.getId());
        if (existing == null) {
            throw new BusinessException("房源不存在");
        }
        checkManageable(existing.getSellerId());
        return baseMapper.updateById(house);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteHouseByIds(Long[] ids) {
        for (Long id : ids) {
            HouseSell house = this.getById(id);
            if (house == null) {
                continue;
            }
            checkManageable(house.getSellerId());
            imageService.deleteByHouse(id, "sell");
            baseMapper.deleteById(id);
        }
        return ids.length;
    }

    @Transactional(rollbackFor = Exception.class)
    public String importHouse(List<HouseSellExcel> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new BusinessException("Excel 内容为空");
        }
        Map<String, Long> nameToId = new HashMap<>();
        for (Map<String, Object> row : baseMapper.selectAllCommunityIdNames()) {
            Object id = row.get("id");
            Object name = row.get("name");
            if (id instanceof Number n && name != null) {
                nameToId.put(name.toString(), n.longValue());
            }
        }
        List<String> errors = new ArrayList<>();
        List<HouseSell> houses = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            HouseSellExcel row = rows.get(i);
            int excelRow = i + 2;
            if (StrUtil.isBlank(row.getAddress())) {
                errors.add("第" + excelRow + "行: 房产地址必填");
                continue;
            }
            if (row.getHouseMoney() == null) {
                errors.add("第" + excelRow + "行: 售价必填");
                continue;
            }
            Long communityId = nameToId.get(StrUtil.blankToDefault(row.getCommunityName(), ""));
            if (communityId == null) {
                errors.add("第" + excelRow + "行: 小区【" + row.getCommunityName() + "】不存在，请先在小区管理中添加");
                continue;
            }
            HouseSell house = new HouseSell();
            house.setCommunityId(communityId);
            house.setAddress(row.getAddress().trim());
            house.setHouseMoney(row.getHouseMoney());
            house.setHouseSize(row.getHouseSize());
            house.setHouseType(row.getHouseType());
            house.setLayout(row.getLayout());
            house.setFloor(row.getFloor());
            house.setTotalFloor(row.getTotalFloor());
            house.setOrientation(row.getOrientation());
            house.setDecoration(row.getDecoration());
            house.setHouseOwner(row.getHouseOwner());
            house.setMobile(row.getMobile());
            house.setDescription(row.getDescription());
            house.setStatus(1);
            house.setType(0);
            house.setSellerId(SecurityUtils.getUserId());
            houses.add(house);
        }
        if (!errors.isEmpty()) {
            String preview = errors.stream().limit(5).reduce((a, b) -> a + "；" + b).orElse("");
            throw new BusinessException("导入校验失败（共 " + errors.size() + " 行错误）：" + preview);
        }
        this.saveBatch(houses);
        return "成功导入 " + houses.size() + " 条售房房源";
    }

    public List<HouseSellExcel> exportList(HouseSellQuery query) {
        List<HouseSell> houses = this.list(buildWrapper(query));
        Map<Long, String> names = communityNameMap();
        List<HouseSellExcel> result = new ArrayList<>();
        for (HouseSell h : houses) {
            HouseSellExcel e = new HouseSellExcel();
            e.setCommunityName(names.get(h.getCommunityId()));
            e.setAddress(h.getAddress());
            e.setHouseMoney(h.getHouseMoney());
            e.setHouseSize(h.getHouseSize());
            e.setHouseType(h.getHouseType());
            e.setLayout(h.getLayout());
            e.setFloor(h.getFloor());
            e.setTotalFloor(h.getTotalFloor());
            e.setOrientation(h.getOrientation());
            e.setDecoration(h.getDecoration());
            e.setHouseOwner(h.getHouseOwner());
            e.setMobile(h.getMobile());
            e.setDescription(h.getDescription());
            result.add(e);
        }
        return result;
    }

    /**
     * 标记为已售（条件更新：仅当当前为待售）。
     * 供订单模块在售房订单支付成功时调用；返回 0 表示房源已被标记（并发/重复支付防护）。
     */
    @Transactional(rollbackFor = Exception.class)
    public int markSold(Long houseId) {
        HouseSell update = new HouseSell();
        update.setType(1);
        return baseMapper.update(update, new LambdaQueryWrapper<HouseSell>()
                .eq(HouseSell::getId, houseId)
                .eq(HouseSell::getType, 0));
    }

    private void fillCommunityName(List<HouseSell> houses) {
        if (houses == null || houses.isEmpty()) {
            return;
        }
        Map<Long, String> names = communityNameMap();
        for (HouseSell h : houses) {
            h.setCommunityName(names.get(h.getCommunityId()));
        }
    }

    private Map<Long, String> communityNameMap() {
        Map<Long, String> map = new HashMap<>();
        for (Map<String, Object> row : baseMapper.selectAllCommunityIdNames()) {
            Object id = row.get("id");
            Object name = row.get("name");
            if (id instanceof Number n) {
                map.put(n.longValue(), name == null ? "" : name.toString());
            }
        }
        return map;
    }
}