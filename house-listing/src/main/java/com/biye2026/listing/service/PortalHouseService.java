package com.biye2026.listing.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.listing.domain.HouseLease;
import com.biye2026.listing.domain.HouseSell;
import com.biye2026.listing.domain.dto.PortalHouseQuery;
import com.biye2026.listing.domain.vo.PortalContactVo;
import com.biye2026.listing.domain.vo.PortalHouseVo;
import com.biye2026.listing.mapper.HouseLeaseMapper;
import com.biye2026.listing.mapper.HouseSellMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * C 端门户房源服务：匿名只读搜索/详情 + 登录态联系方式。
 * 设计原则（docs/portal-design.md §4.2）：
 *  - 服务端强制 status=1（已上架）与 type=0（出租中/待售），已售/已租/下架绝不出现在 C 端；
 *  - VO 白名单输出，手机号脱敏，完整联系方式仅走 contact 接口；
 *  - 不复用员工侧 Service（其可见性分支依赖登录上下文），门户自建 wrapper。
 */
@Service
public class PortalHouseService {

    @Autowired
    private HouseLeaseMapper leaseMapper;
    @Autowired
    private HouseSellMapper sellMapper;
    @Autowired
    private HouseImageService imageService;

    /** 房源类别合法性 */
    public static boolean validCategory(String category) {
        return "lease".equals(category) || "sell".equals(category);
    }

    /** C 端搜索：强制已上架 + 可租/可售；keyword 地址或小区名 OR 模糊 */
    public PageResult<PortalHouseVo> page(String category, PortalHouseQuery query) {
        if (!validCategory(category)) {
            throw new BusinessException("房源类别仅支持 lease / sell");
        }
        Map<Long, String> names = communityNameMap();
        List<Long> kwIds = matchedCommunityIds(query.getKeyword(), names);
        if ("lease".equals(category)) {
            IPage<HouseLease> page = leaseMapper.selectPage(query.toPage(), leaseWrapper(query, kwIds));
            List<PortalHouseVo> records = new ArrayList<>();
            for (HouseLease h : page.getRecords()) {
                records.add(toLeaseVo(h, names));
            }
            return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
        }
        IPage<HouseSell> page = sellMapper.selectPage(query.toPage(), sellWrapper(query, kwIds));
        List<PortalHouseVo> records = new ArrayList<>();
        for (HouseSell h : page.getRecords()) {
            records.add(toSellVo(h, names));
        }
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /** C 端详情：仅已上架且可租/可售；附多图与描述；手机号脱敏 */
    public PortalHouseVo detail(String category, Long id) {
        if (!validCategory(category)) {
            throw new BusinessException("房源类别仅支持 lease / sell");
        }
        Map<Long, String> names = communityNameMap();
        if ("lease".equals(category)) {
            HouseLease h = leaseMapper.selectById(id);
            if (h == null || !Integer.valueOf(1).equals(h.getStatus()) || !Integer.valueOf(0).equals(h.getType())) {
                throw new BusinessException("房源不存在或已下架");
            }
            PortalHouseVo vo = toLeaseVo(h, names);
            vo.setImageUrls(imageService.listByHouse(id, "lease").stream()
                    .map(com.biye2026.listing.domain.HouseImage::getUrl).toList());
            vo.setDescription(h.getDescription());
            return vo;
        }
        HouseSell h = sellMapper.selectById(id);
        if (h == null || !Integer.valueOf(1).equals(h.getStatus()) || !Integer.valueOf(0).equals(h.getType())) {
            throw new BusinessException("房源不存在或已下架");
        }
        PortalHouseVo vo = toSellVo(h, names);
        vo.setImageUrls(imageService.listByHouse(id, "sell").stream()
                .map(com.biye2026.listing.domain.HouseImage::getUrl).toList());
        vo.setDescription(h.getDescription());
        return vo;
    }

    /** 仅登录态：卖方 userId（供发起在线聊天）+ 完整手机号 */
    public PortalContactVo contact(String category, Long id) {
        if (!validCategory(category)) {
            throw new BusinessException("房源类别仅支持 lease / sell");
        }
        PortalContactVo vo = new PortalContactVo();
        if ("lease".equals(category)) {
            HouseLease h = requireVisibleLease(id);
            vo.setSellerUserId(h.getSellerId());
            vo.setSellerName(h.getHouseOwner());
            vo.setMobile(h.getMobile());
        } else {
            HouseSell h = requireVisibleSell(id);
            vo.setSellerUserId(h.getSellerId());
            vo.setSellerName(h.getHouseOwner());
            vo.setMobile(h.getMobile());
        }
        return vo;
    }

    /** 按类别+ID 加载并映射 VO；房源不存在返回 null（收藏列表失效跳过用） */
    public PortalHouseVo voOf(String kind, Long houseId) {
        Map<Long, String> names = communityNameMap();
        if ("lease".equals(kind)) {
            HouseLease h = leaseMapper.selectById(houseId);
            return h == null ? null : toLeaseVo(h, names);
        }
        if ("sell".equals(kind)) {
            HouseSell h = sellMapper.selectById(houseId);
            return h == null ? null : toSellVo(h, names);
        }
        return null;
    }

    private HouseLease requireVisibleLease(Long id) {
        HouseLease h = leaseMapper.selectById(id);
        if (h == null || !Integer.valueOf(1).equals(h.getStatus()) || !Integer.valueOf(0).equals(h.getType())) {
            throw new BusinessException("房源不存在或已下架");
        }
        return h;
    }

    private HouseSell requireVisibleSell(Long id) {
        HouseSell h = sellMapper.selectById(id);
        if (h == null || !Integer.valueOf(1).equals(h.getStatus()) || !Integer.valueOf(0).equals(h.getType())) {
            throw new BusinessException("房源不存在或已下架");
        }
        return h;
    }

    private LambdaQueryWrapper<HouseLease> leaseWrapper(PortalHouseQuery q, List<Long> kwIds) {
        LambdaQueryWrapper<HouseLease> w = new LambdaQueryWrapper<>();
        // 服务端强制：已上架 + 出租中
        w.eq(HouseLease::getStatus, 1).eq(HouseLease::getType, 0);
        if (q.getCommunityId() != null) {
            w.eq(HouseLease::getCommunityId, q.getCommunityId());
        }
        if (StrUtil.isNotBlank(q.getKeyword())) {
            String kw = q.getKeyword().trim();
            w.and(x -> {
                x.like(HouseLease::getAddress, kw);
                if (!kwIds.isEmpty()) {
                    x.or().in(HouseLease::getCommunityId, kwIds);
                }
            });
        }
        if (StrUtil.isNotBlank(q.getLayout())) {
            w.like(HouseLease::getLayout, q.getLayout().trim());
        }
        if (StrUtil.isNotBlank(q.getDecoration())) {
            w.eq(HouseLease::getDecoration, q.getDecoration().trim());
        }
        if (StrUtil.isNotBlank(q.getOrientation())) {
            w.eq(HouseLease::getOrientation, q.getOrientation().trim());
        }
        if (StrUtil.isNotBlank(q.getHouseType())) {
            w.eq(HouseLease::getHouseType, q.getHouseType().trim());
        }
        if (q.getMinPrice() != null) {
            w.ge(HouseLease::getHouseMoney, q.getMinPrice());
        }
        if (q.getMaxPrice() != null) {
            w.le(HouseLease::getHouseMoney, q.getMaxPrice());
        }
        if ("price_asc".equals(q.getSort())) {
            w.orderByAsc(HouseLease::getHouseMoney).orderByDesc(HouseLease::getId);
        } else if ("price_desc".equals(q.getSort())) {
            w.orderByDesc(HouseLease::getHouseMoney).orderByDesc(HouseLease::getId);
        } else {
            w.orderByDesc(HouseLease::getCreateTime).orderByDesc(HouseLease::getId);
        }
        return w;
    }

    private LambdaQueryWrapper<HouseSell> sellWrapper(PortalHouseQuery q, List<Long> kwIds) {
        LambdaQueryWrapper<HouseSell> w = new LambdaQueryWrapper<>();
        // 服务端强制：已上架 + 待售（已售绝不出现在 C 端）
        w.eq(HouseSell::getStatus, 1).eq(HouseSell::getType, 0);
        if (q.getCommunityId() != null) {
            w.eq(HouseSell::getCommunityId, q.getCommunityId());
        }
        if (StrUtil.isNotBlank(q.getKeyword())) {
            String kw = q.getKeyword().trim();
            w.and(x -> {
                x.like(HouseSell::getAddress, kw);
                if (!kwIds.isEmpty()) {
                    x.or().in(HouseSell::getCommunityId, kwIds);
                }
            });
        }
        if (StrUtil.isNotBlank(q.getLayout())) {
            w.like(HouseSell::getLayout, q.getLayout().trim());
        }
        if (StrUtil.isNotBlank(q.getDecoration())) {
            w.eq(HouseSell::getDecoration, q.getDecoration().trim());
        }
        if (StrUtil.isNotBlank(q.getOrientation())) {
            w.eq(HouseSell::getOrientation, q.getOrientation().trim());
        }
        if (StrUtil.isNotBlank(q.getHouseType())) {
            w.eq(HouseSell::getHouseType, q.getHouseType().trim());
        }
        if (q.getMinPrice() != null) {
            w.ge(HouseSell::getHouseMoney, q.getMinPrice());
        }
        if (q.getMaxPrice() != null) {
            w.le(HouseSell::getHouseMoney, q.getMaxPrice());
        }
        if ("price_asc".equals(q.getSort())) {
            w.orderByAsc(HouseSell::getHouseMoney).orderByDesc(HouseSell::getId);
        } else if ("price_desc".equals(q.getSort())) {
            w.orderByDesc(HouseSell::getHouseMoney).orderByDesc(HouseSell::getId);
        } else {
            w.orderByDesc(HouseSell::getCreateTime).orderByDesc(HouseSell::getId);
        }
        return w;
    }

    private PortalHouseVo toLeaseVo(HouseLease h, Map<Long, String> names) {
        PortalHouseVo vo = new PortalHouseVo();
        vo.setId(h.getId());
        vo.setCategory("lease");
        vo.setAddress(h.getAddress());
        vo.setHouseMoney(h.getHouseMoney());
        vo.setInitMoney(h.getInitMoney());
        vo.setHouseSize(h.getHouseSize());
        vo.setHouseType(h.getHouseType());
        vo.setLayout(h.getLayout());
        vo.setFloor(h.getFloor());
        vo.setTotalFloor(h.getTotalFloor());
        vo.setOrientation(h.getOrientation());
        vo.setDecoration(h.getDecoration());
        vo.setCommunityId(h.getCommunityId());
        vo.setCommunityName(names.get(h.getCommunityId()));
        vo.setImageUrl(h.getImageUrl());
        vo.setSellerName(h.getHouseOwner());
        vo.setMobileMasked(maskMobile(h.getMobile()));
        vo.setStatus(h.getStatus());
        vo.setType(h.getType());
        return vo;
    }

    private PortalHouseVo toSellVo(HouseSell h, Map<Long, String> names) {
        PortalHouseVo vo = new PortalHouseVo();
        vo.setId(h.getId());
        vo.setCategory("sell");
        vo.setAddress(h.getAddress());
        vo.setHouseMoney(h.getHouseMoney());
        vo.setHouseSize(h.getHouseSize());
        vo.setHouseType(h.getHouseType());
        vo.setLayout(h.getLayout());
        vo.setFloor(h.getFloor());
        vo.setTotalFloor(h.getTotalFloor());
        vo.setOrientation(h.getOrientation());
        vo.setDecoration(h.getDecoration());
        vo.setCommunityId(h.getCommunityId());
        vo.setCommunityName(names.get(h.getCommunityId()));
        vo.setImageUrl(h.getImageUrl());
        vo.setSellerName(h.getHouseOwner());
        vo.setMobileMasked(maskMobile(h.getMobile()));
        vo.setStatus(h.getStatus());
        vo.setType(h.getType());
        return vo;
    }

    /** 手机号脱敏：保留前3后4（138****5678）；异常长度给占位 */
    public static String maskMobile(String mobile) {
        if (StrUtil.isBlank(mobile)) {
            return "";
        }
        String m = mobile.trim();
        if (m.length() < 7) {
            return "****";
        }
        return m.substring(0, 3) + "****" + m.substring(m.length() - 4);
    }

    /** 小区 id->name（跨模块只读查询；小区数量少，直接查） */
    private Map<Long, String> communityNameMap() {
        Map<Long, String> map = new HashMap<>();
        for (Map<String, Object> row : leaseMapper.selectAllCommunityIdNames()) {
            Object id = row.get("id");
            Object name = row.get("name");
            if (id instanceof Number n) {
                map.put(n.longValue(), name == null ? "" : name.toString());
            }
        }
        return map;
    }

    /** keyword 命中的小区ID（小区名包含关键词） */
    private List<Long> matchedCommunityIds(String keyword, Map<Long, String> names) {
        List<Long> ids = new ArrayList<>();
        if (StrUtil.isBlank(keyword)) {
            return ids;
        }
        String kw = keyword.trim();
        for (Map.Entry<Long, String> e : names.entrySet()) {
            if (e.getValue() != null && e.getValue().contains(kw)) {
                ids.add(e.getKey());
            }
        }
        return ids;
    }
}