package com.biye2026.listing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.listing.domain.HouseImage;
import com.biye2026.listing.mapper.HouseImageMapper;
import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 房源图片服务：按房源查询、整体替换、删除。
 */
@Service
public class HouseImageService extends ServiceImpl<HouseImageMapper, HouseImage> {

    public List<HouseImage> listByHouse(Long houseId, String houseKind) {
        return this.list(new LambdaQueryWrapper<HouseImage>()
                .eq(HouseImage::getHouseId, houseId)
                .eq(HouseImage::getHouseKind, houseKind)
                .orderByAsc(HouseImage::getSort)
                .orderByAsc(HouseImage::getId));
    }

    /** 整体替换某房源的图片（先删后插，sort 按传入顺序） */
    @Transactional(rollbackFor = Exception.class)
    public int replaceImages(Long houseId, String houseKind, List<String> urls) {
        deleteByHouse(houseId, houseKind);
        if (urls == null || urls.isEmpty()) {
            return 0;
        }
        List<HouseImage> images = new ArrayList<>();
        int sort = 0;
        for (String url : urls) {
            if (StrUtil.isBlank(url)) {
                continue;
            }
            HouseImage img = new HouseImage();
            img.setHouseId(houseId);
            img.setHouseKind(houseKind);
            img.setUrl(url.trim());
            img.setSort(sort++);
            images.add(img);
        }
        return images.isEmpty() ? 0 : this.saveBatch(images) ? images.size() : 0;
    }

    public int deleteByHouse(Long houseId, String houseKind) {
        return baseMapper.delete(new LambdaQueryWrapper<HouseImage>()
                .eq(HouseImage::getHouseId, houseId)
                .eq(HouseImage::getHouseKind, houseKind));
    }
}