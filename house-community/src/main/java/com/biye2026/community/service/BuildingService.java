package com.biye2026.community.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.community.domain.Building;
import com.biye2026.community.domain.Community;
import com.biye2026.community.domain.dto.BuildingQuery;
import com.biye2026.community.mapper.BuildingMapper;
import com.biye2026.community.mapper.CommunityMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 楼栋服务：CRUD、按小区联查名称回显。
 */
@Service
public class BuildingService extends ServiceImpl<BuildingMapper, Building> {

    @Autowired
    private CommunityMapper communityMapper;

    public IPage<Building> selectBuildingPage(BuildingQuery query) {
        LambdaQueryWrapper<Building> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (query.getCommunityId() != null) {
                qw.eq(Building::getCommunityId, query.getCommunityId());
            }
            if (StrUtil.isNotBlank(query.getBuildingNo())) {
                qw.like(Building::getBuildingNo, query.getBuildingNo());
            }
        }
        qw.orderByAsc(Building::getCommunityId).orderByAsc(Building::getId);
        IPage<Building> page = this.page(PageUtil.initMpPage(query), qw);
        fillCommunityName(page.getRecords());
        return page;
    }

    /** 某小区下的楼栋（级联下拉） */
    public List<Building> selectByCommunityId(Long communityId) {
        return this.list(new LambdaQueryWrapper<Building>()
                .eq(Building::getCommunityId, communityId)
                .orderByAsc(Building::getId));
    }

    public int insertBuilding(Building building) {
        checkCommunityExists(building.getCommunityId());
        return baseMapper.insert(building);
    }

    public int updateBuilding(Building building) {
        checkCommunityExists(building.getCommunityId());
        return baseMapper.updateById(building);
    }

    public int deleteBuildingByIds(Long[] ids) {
        for (Long id : ids) {
            if (this.getById(id) == null) {
                continue;
            }
            baseMapper.deleteById(id);
        }
        return ids.length;
    }

    private void checkCommunityExists(Long communityId) {
        if (communityId == null || communityMapper.selectById(communityId) == null) {
            throw new BusinessException("所属小区不存在");
        }
    }

    /** 批量填充小区名称 */
    private void fillCommunityName(List<Building> buildings) {
        if (buildings == null || buildings.isEmpty()) {
            return;
        }
        Set<Long> ids = buildings.stream()
                .map(Building::getCommunityId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return;
        }
        List<Community> communities = communityMapper.selectBatchIds(ids);
        Map<Long, String> nameMap = communities.stream()
                .collect(Collectors.toMap(Community::getId, Community::getName, (a, b) -> a));
        for (Building b : buildings) {
            b.setCommunityName(nameMap.get(b.getCommunityId()));
        }
    }
}