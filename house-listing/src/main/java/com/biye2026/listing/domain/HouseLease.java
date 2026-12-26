package com.biye2026.listing.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.biye2026.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/**
 * 租房房产实体（对应 house_lease 表，基于论文表 4-1 补充）。
 * status 审核状态：0待审核 1已上架 2审核拒绝 3已下架；type 出租状态：0出租中 1已租。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("house_lease")
public class HouseLease extends BaseEntity {

    @TableId(value = "id")
    private Long id;

    /** 所属小区ID */
    private Long communityId;

    /** 房产地址 */
    private String address;

    /** 租金（元/月） */
    private BigDecimal houseMoney;

    /** 押金/意向金 */
    private BigDecimal initMoney;

    /** 面积（㎡） */
    private BigDecimal houseSize;

    /** 房产类型：公寓/别墅/住宅/平房等 */
    private String houseType;

    /** 户型，如 3室2厅 */
    private String layout;

    /** 所在楼层 */
    private Integer floor;

    /** 总楼层 */
    private Integer totalFloor;

    /** 朝向 */
    private String orientation;

    /** 装修：毛坯/简装/精装/豪装 */
    private String decoration;

    /** 房东姓名 */
    private String houseOwner;

    /** 房东/经纪人用户ID */
    private Long sellerId;

    /** 联系电话 */
    private String mobile;

    /** 主图URL（多图见 house_image） */
    private String imageUrl;

    /** 房源描述 */
    private String description;

    /** 备注 */
    private String remark;

    /** 审核状态：0待审核 1已上架 2审核拒绝 3已下架 */
    private Integer status;

    /** 出租状态：0出租中 1已租 */
    private Integer type;

    /** 小区名称（联查回显，非持久化字段） */
    @TableField(exist = false)
    private String communityName;

    /** 多图 URL 列表（详情回显，非持久化字段） */
    @TableField(exist = false)
    private List<String> imageUrls;
}