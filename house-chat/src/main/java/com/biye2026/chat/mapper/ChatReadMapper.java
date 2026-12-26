package com.biye2026.chat.mapper;

import com.biye2026.chat.domain.vo.HouseInfoVo;
import com.biye2026.chat.domain.vo.UserBriefVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 聊天模块专用只读 Mapper：跨模块数据一律以只读 SQL 获取，
 * 不引入 house-listing / house-order / house-system 的 Java 依赖。
 */
public interface ChatReadMapper {

    /** 按 ID 查询租房房源（含卖方） */
    @Select("SELECT id, address, house_money AS price, layout, house_size AS houseSize, "
            + "image_url AS imageUrl, status, type, seller_id AS sellerId "
            + "FROM house_lease WHERE id = #{houseId} AND del_flag = 0")
    HouseInfoVo getLeaseHouse(@Param("houseId") Long houseId);

    /** 按 ID 查询售房房源（含卖方） */
    @Select("SELECT id, address, house_money AS price, layout, house_size AS houseSize, "
            + "image_url AS imageUrl, status, type, seller_id AS sellerId "
            + "FROM house_sell WHERE id = #{houseId} AND del_flag = 0")
    HouseInfoVo getSellHouse(@Param("houseId") Long houseId);

    /** 卖方可推荐的自有已上架租房房源 */
    @Select("SELECT id, address, house_money AS price, layout, house_size AS houseSize, "
            + "image_url AS imageUrl, status, type, seller_id AS sellerId "
            + "FROM house_lease WHERE seller_id = #{sellerId} AND status = 1 AND del_flag = 0 ORDER BY id DESC")
    List<HouseInfoVo> listSellerLeaseHouses(@Param("sellerId") Long sellerId);

    /** 卖方可推荐的自有已上架售房房源 */
    @Select("SELECT id, address, house_money AS price, layout, house_size AS houseSize, "
            + "image_url AS imageUrl, status, type, seller_id AS sellerId "
            + "FROM house_sell WHERE seller_id = #{sellerId} AND status = 1 AND del_flag = 0 ORDER BY id DESC")
    List<HouseInfoVo> listSellerSellHouses(@Param("sellerId") Long sellerId);

    /** 用户昵称/头像/角色 */
    @Select("SELECT id, username, nickname, avatar, user_type AS userType "
            + "FROM sys_user WHERE id = #{userId} AND del_flag = 0")
    UserBriefVo getUserBrief(@Param("userId") Long userId);

    /** 卖方与会员是否存在业务往来（订单 / 预约 / 既有会话） */
    @Select("SELECT CASE WHEN ("
            + "EXISTS(SELECT 1 FROM house_lease_order WHERE seller_id = #{sellerId} AND user_id = #{memberId} AND del_flag = 0) "
            + "OR EXISTS(SELECT 1 FROM house_sell_order WHERE seller_id = #{sellerId} AND user_id = #{memberId} AND del_flag = 0) "
            + "OR EXISTS(SELECT 1 FROM appointment WHERE agent_id = #{sellerId} AND user_id = #{memberId} AND del_flag = 0) "
            + "OR EXISTS(SELECT 1 FROM chat_conversation WHERE user_low_id = #{low} AND user_high_id = #{high})"
            + ") THEN 1 ELSE 0 END")
    int hasBusinessRelation(@Param("sellerId") Long sellerId,
                            @Param("memberId") Long memberId,
                            @Param("low") Long low,
                            @Param("high") Long high);
}
