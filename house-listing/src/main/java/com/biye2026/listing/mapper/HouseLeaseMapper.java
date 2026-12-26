package com.biye2026.listing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.listing.domain.HouseLease;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 租房房源 Mapper。
 */
public interface HouseLeaseMapper extends BaseMapper<HouseLease> {

    /**
     * 跨模块只读：全量小区 id/name（房源列表联查名称回显用，避免 Java 级模块依赖）。
     * 注意 BIGINT UNSIGNED 经 JDBC 返回数值类型，服务层用 Number 转换。
     */
    @Select("SELECT id, name FROM community WHERE del_flag = 0 ORDER BY id")
    List<Map<String, Object>> selectAllCommunityIdNames();
}