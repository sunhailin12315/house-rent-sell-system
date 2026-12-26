package com.biye2026.listing.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.listing.domain.HouseLease;
import com.biye2026.listing.domain.dto.HouseLeaseExcel;
import com.biye2026.listing.domain.dto.HouseLeaseQuery;
import com.biye2026.listing.mapper.HouseLeaseMapper;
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
 * 租房房源服务：分页/详情/CRUD/上下架、Excel 导入导出、会员可见性控制。
 * 可见性：员工（ADMIN/AGENT）看全部；会员强制只看 status=1（已上架）。
 */
@Service
public class HouseLeaseService extends ServiceImpl<HouseLeaseMapper, HouseLease> {

    @Autowired
    private HouseImageService imageService;

    /** 当前用户是否为员工（管理员或经纪人）：房源全量视角 */
    private boolean isStaff() {
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu == null) {
            return false;
        }
        return Boolean.TRUE.equals(lu.getAdmin())
                || (lu.getRoles() != null && lu.getRoles().contains("AGENT"));
    }

    /** 当前用户是否为房主（非管理员）：房源管理仅限本人发布 */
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

    private LambdaQueryWrapper<HouseLease> buildWrapper(HouseLeaseQuery query) {
        LambdaQueryWrapper<HouseLease> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (query.getCommunityId() != null) {
                qw.eq(HouseLease::getCommunityId, query.getCommunityId());
            }
            if (StrUtil.isNotBlank(query.getAddress())) {
                qw.like(HouseLease::getAddress, query.getAddress());
            }
            if (StrUtil.isNotBlank(query.getHouseType())) {
                qw.eq(HouseLease::getHouseType, query.getHouseType());
            }
            if (StrUtil.isNotBlank(query.getLayout())) {
                qw.like(HouseLease::getLayout, query.getLayout());
            }
            if (StrUtil.isNotBlank(query.getDecoration())) {
                qw.eq(HouseLease::getDecoration, query.getDecoration());
            }
            if (StrUtil.isNotBlank(query.getOrientation())) {
                qw.eq(HouseLease::getOrientation, query.getOrientation());
            }
            if (query.getSellerId() != null) {
                qw.eq(HouseLease::getSellerId, query.getSellerId());
            }
            if (query.getMinHouseMoney() != null) {
                qw.ge(HouseLease::getHouseMoney, query.getMinHouseMoney());
            }
            if (query.getMaxHouseMoney() != null) {
                qw.le(HouseLease::getHouseMoney, query.getMaxHouseMoney());
            }
            if (isStaff()) {
                if (query.getStatus() != null) {
                    qw.eq(HouseLease::getStatus, query.getStatus());
                }
            } else if (isOwner()) {
                // 房主：自有房源（任意状态）+ 全网已上架房源（浏览市场）
                Long selfId = SecurityUtils.getUserId();
                qw.and(w -> w.eq(HouseLease::getSellerId, selfId)
                        .or(x -> x.eq(HouseLease::getStatus, 1)));
                if (query.getStatus() != null) {
                    qw.eq(HouseLease::getStatus, query.getStatus());
                }
            } else {
                // 会员只能看已上架
                qw.eq(HouseLease::getStatus, 1);
            }
            if (query.getType() != null) {
                qw.eq(HouseLease::getType, query.getType());
            }
        }
        qw.orderByDesc(HouseLease::getCreateTime).orderByDesc(HouseLease::getId);
        return qw;
    }

    public IPage<HouseLease> selectHousePage(HouseLeaseQuery query) {
        IPage<HouseLease> page = this.page(PageUtil.initMpPage(query), buildWrapper(query));
        fillCommunityName(page.getRecords());
        return page;
    }

    /** 详情：会员仅可见已上架；附多图与小区名 */
    public HouseLease selectHouseById(Long id) {
        HouseLease house = this.getById(id);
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
        house.setImageUrls(imageService.listByHouse(id, "lease")
                .stream().map(com.biye2026.listing.domain.HouseImage::getUrl).toList());
        Map<Long, String> names = communityNameMap();
        house.setCommunityName(names.get(house.getCommunityId()));
        return house;
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertHouse(HouseLease house) {
        if (house.getStatus() == null) {
            house.setStatus(1); // 员工录入默认直接上架（与示例数据一致，房源审核在订单侧）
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
    public int updateHouse(HouseLease house) {
        HouseLease existing = this.getById(house.getId());
        if (existing == null) {
            throw new BusinessException("房源不存在");
        }
        checkManageable(existing.getSellerId());
        return baseMapper.updateById(house);
    }

    /** 上下架：仅允许 1(上架) <-> 3(下架) 互转 */
    public int changeStatus(Long id, Integer targetStatus) {
        if (targetStatus == null || (targetStatus != 1 && targetStatus != 3)) {
            throw new BusinessException("目标状态只能是 1(上架) 或 3(下架)");
        }
        HouseLease house = this.getById(id);
        if (house == null) {
            throw new BusinessException("房源不存在");
        }
        checkManageable(house.getSellerId());
        if (!Integer.valueOf(1).equals(house.getStatus()) && !Integer.valueOf(3).equals(house.getStatus())) {
            throw new BusinessException("当前状态不支持上下架操作");
        }
        if (house.getStatus().equals(targetStatus)) {
            return 0;
        }
        HouseLease update = new HouseLease();
        update.setId(id);
        update.setStatus(targetStatus);
        return baseMapper.updateById(update);
    }

    /** 删除房源（逻辑删除）+ 联动删除图片 */
    @Transactional(rollbackFor = Exception.class)
    public int deleteHouseByIds(Long[] ids) {
        for (Long id : ids) {
            HouseLease house = this.getById(id);
            if (house == null) {
                continue;
            }
            checkManageable(house.getSellerId());
            imageService.deleteByHouse(id, "lease");
            baseMapper.deleteById(id);
        }
        return ids.length;
    }

    /** Excel 导入：整表校验，全部通过才落库（事务完整性） */
    @Transactional(rollbackFor = Exception.class)
    public String importHouse(List<HouseLeaseExcel> rows) {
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
        List<HouseLease> houses = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            HouseLeaseExcel row = rows.get(i);
            int excelRow = i + 2; // 第 1 行为表头
            if (StrUtil.isBlank(row.getAddress())) {
                errors.add("第" + excelRow + "行: 房产地址必填");
                continue;
            }
            if (row.getHouseMoney() == null) {
                errors.add("第" + excelRow + "行: 租金必填");
                continue;
            }
            Long communityId = nameToId.get(StrUtil.blankToDefault(row.getCommunityName(), ""));
            if (communityId == null) {
                errors.add("第" + excelRow + "行: 小区【" + row.getCommunityName() + "】不存在，请先在小区管理中添加");
                continue;
            }
            HouseLease house = new HouseLease();
            house.setCommunityId(communityId);
            house.setAddress(row.getAddress().trim());
            house.setHouseMoney(row.getHouseMoney());
            house.setInitMoney(row.getInitMoney());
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
        return "成功导入 " + houses.size() + " 条租房房源";
    }

    /** Excel 导出：按当前条件查询全部（上限交由分页插件 500 条/页保护，导出走 list 全量） */
    public List<HouseLeaseExcel> exportList(HouseLeaseQuery query) {
        List<HouseLease> houses = this.list(buildWrapper(query));
        Map<Long, String> names = communityNameMap();
        List<HouseLeaseExcel> result = new ArrayList<>();
        for (HouseLease h : houses) {
            HouseLeaseExcel e = new HouseLeaseExcel();
            e.setCommunityName(names.get(h.getCommunityId()));
            e.setAddress(h.getAddress());
            e.setHouseMoney(h.getHouseMoney());
            e.setInitMoney(h.getInitMoney());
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
     * 标记为已租（条件更新：仅当当前为出租中）。
     * 供订单模块在租房订单支付/完成时调用，避免并发重复更新。
     */
    @Transactional(rollbackFor = Exception.class)
    public int markRented(Long houseId) {
        HouseLease update = new HouseLease();
        update.setType(1);
        return baseMapper.update(update, new LambdaQueryWrapper<HouseLease>()
                .eq(HouseLease::getId, houseId)
                .eq(HouseLease::getType, 0));
    }

    private void fillCommunityName(List<HouseLease> houses) {
        if (houses == null || houses.isEmpty()) {
            return;
        }
        Map<Long, String> names = communityNameMap();
        for (HouseLease h : houses) {
            h.setCommunityName(names.get(h.getCommunityId()));
        }
    }

    /** 小区 id->name（跨模块只读查询；小区数量少，直接查） */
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