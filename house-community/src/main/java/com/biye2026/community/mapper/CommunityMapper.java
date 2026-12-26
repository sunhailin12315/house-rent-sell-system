package com.biye2026.community.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.community.domain.Community;
import org.apache.ibatis.annotations.Select;

/**
 * 小区 Mapper。
 * countLeaseHouses / countSellHouses 为跨模块只读统计（删除保护用）：
 * 模块化单体内允许 SQL 级只读引用，避免 Java 级模块耦合。
 */
public interface CommunityMapper extends BaseMapper<Community> {

    @Select("SELECT COUNT(*) FROM house_lease WHERE del_flag = 0 AND community_id = #{communityId}")
    Long countLeaseHouses(Long communityId);

    @Select("SELECT COUNT(*) FROM house_sell WHERE del_flag = 0 AND community_id = #{communityId}")
    Long countSellHouses(Long communityId);
}