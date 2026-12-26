package com.biye2026.listing.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * C 端门户房源 VO（白名单输出：不含 remark / sellerId / 完整手机号 / 审计字段）。
 * 公开接口手机号恒为脱敏形态；完整联系方式仅走登录态的 contact 接口。
 */
@Data
public class PortalHouseVo {

    /** 房源ID */
    private Long id;

    /** 类别：lease/sell */
    private String category;

    /** 房产地址 */
    private String address;

    /** 租金（元/月）或售价（元） */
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

    /** 小区ID */
    private Long communityId;

    /** 小区名称（联查回显） */
    private String communityName;

    /** 主图URL */
    private String imageUrl;

    /** 房东/经纪人姓名 */
    private String sellerName;

    /** 脱敏手机号（138****5678） */
    private String mobileMasked;

    // ---- 详情接口附加 ----

    /** 多图URL列表 */
    private List<String> imageUrls;

    /** 房源描述 */
    private String description;

    // ---- 收藏列表附加（仅登录态接口）----

    /** 审核状态：1已上架 3已下架（收藏失效标记用） */
    private Integer status;

    /** lease: 0出租中 1已租；sell: 0待售 1已售 */
    private Integer type;

    /** 收藏时间 */
    private LocalDateTime favoritedTime;
}