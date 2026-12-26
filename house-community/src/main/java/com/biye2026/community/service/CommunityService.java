package com.biye2026.community.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.community.domain.Community;
import com.biye2026.community.domain.dto.CommunityQuery;
import com.biye2026.community.mapper.BuildingMapper;
import com.biye2026.community.mapper.CommunityMapper;
import com.biye2026.community.domain.Building;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 小区服务：CRUD、名称唯一校验、删除保护（有楼栋/房源引用时禁止删除）。
 */
@Service
public class CommunityService extends ServiceImpl<CommunityMapper, Community> {

    @Autowired
    private BuildingMapper buildingMapper;

    public IPage<Community> selectCommunityPage(CommunityQuery query) {
        LambdaQueryWrapper<Community> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getName())) {
                qw.like(Community::getName, query.getName());
            }
            if (StrUtil.isNotBlank(query.getRegion())) {
                qw.like(Community::getRegion, query.getRegion());
            }
        }
        qw.orderByAsc(Community::getId);
        return this.page(PageUtil.initMpPage(query), qw);
    }

    /** 全部小区（下拉框用） */
    public List<Community> selectCommunityListAll() {
        return this.list(new LambdaQueryWrapper<Community>().orderByAsc(Community::getId));
    }

    public int insertCommunity(Community community) {
        checkNameUnique(community);
        return baseMapper.insert(community);
    }

    public int updateCommunity(Community community) {
        checkNameUnique(community);
        return baseMapper.updateById(community);
    }

    private void checkNameUnique(Community community) {
        long id = community.getId() == null ? -1L : community.getId();
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<Community>()
                .eq(Community::getName, community.getName())
                .ne(Community::getId, id));
        if (count != null && count > 0) {
            throw new BusinessException("小区名称已存在");
        }
    }

    /** 删除保护：存在楼栋或房源引用时不允许删除 */
    public int deleteCommunityByIds(Long[] ids) {
        for (Long id : ids) {
            Community c = this.getById(id);
            if (c == null) {
                continue;
            }
            Long buildings = buildingMapper.selectCount(new LambdaQueryWrapper<Building>()
                    .eq(Building::getCommunityId, id));
            if (buildings != null && buildings > 0) {
                throw new BusinessException("小区【" + c.getName() + "】下存在楼栋，不允许删除");
            }
            Long leases = baseMapper.countLeaseHouses(id);
            if (leases != null && leases > 0) {
                throw new BusinessException("小区【" + c.getName() + "】下存在租房房源，不允许删除");
            }
            Long sells = baseMapper.countSellHouses(id);
            if (sells != null && sells > 0) {
                throw new BusinessException("小区【" + c.getName() + "】下存在售房房源，不允许删除");
            }
            baseMapper.deleteById(id);
        }
        return ids.length;
    }
}