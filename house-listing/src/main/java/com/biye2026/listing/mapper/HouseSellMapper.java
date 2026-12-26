package com.biye2026.listing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.listing.domain.HouseSell;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 售房房源 Mapper。
 */
public interface HouseSellMapper extends BaseMapper<HouseSell> {

    /** 跨模块只读：全量小区 id/name（列表联查名称回显用）。 */
    @Select("SELECT id, name FROM community WHERE del_flag = 0 ORDER BY id")
    List<Map<String, Object>> selectAllCommunityIdNames();
}