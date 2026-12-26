package com.biye2026.chat.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 房源卡片快照：发送时固化，房源事后改价/下架/删除不影响历史消息展示。
 */
@Data
public class HouseCard implements Serializable {

    private Long houseId;
    private String houseKind;
    private String address;
    private BigDecimal price;
    private String layout;
    private BigDecimal houseSize;
    private String imageUrl;
    /** 发送时刻的审核/上架状态：0待审核 1已上架 2拒绝 3已下架 */
    private Integer status;
}
