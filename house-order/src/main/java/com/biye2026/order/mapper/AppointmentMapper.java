package com.biye2026.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.biye2026.order.domain.Appointment;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 预约看房 Mapper。
 * selectHouseAddress 为跨模块只读回显（lease/sell 两表按 house_kind 分查），避免 Java 级模块耦合。
 */
public interface AppointmentMapper extends BaseMapper<Appointment> {

    @Select("SELECT address FROM house_lease WHERE id = #{houseId} AND del_flag = 0")
    String selectLeaseAddress(Long houseId);

    @Select("SELECT address FROM house_sell WHERE id = #{houseId} AND del_flag = 0")
    String selectSellAddress(Long houseId);
}