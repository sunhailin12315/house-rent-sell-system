package com.biye2026.listing.controller;

import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.listing.domain.vo.PortalHouseVo;
import com.biye2026.listing.service.HouseFavoriteService;
import com.biye2026.security.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 房源收藏控制器（仅登录态，无权限串——与订单取消/预约取消同一模式；userId 恒取登录上下文）。
 */
@RestController
@RequestMapping("/listing/favorite")
public class HouseFavoriteController {

    @Autowired
    private HouseFavoriteService favoriteService;

    /** 收藏（幂等） */
    @PostMapping("/{houseKind}/{houseId}")
    @Log(title = "房源收藏", businessType = BusinessType.INSERT)
    public Result<Void> add(@PathVariable String houseKind, @PathVariable Long houseId) {
        favoriteService.add(SecurityUtils.getUserId(), houseKind, houseId);
        return Result.success();
    }

    /** 取消收藏（物理删除） */
    @DeleteMapping("/{houseKind}/{houseId}")
    @Log(title = "房源收藏", businessType = BusinessType.DELETE)
    public Result<Void> cancel(@PathVariable String houseKind, @PathVariable Long houseId) {
        favoriteService.cancel(SecurityUtils.getUserId(), houseKind, houseId);
        return Result.success();
    }

    /** 是否已收藏 */
    @GetMapping("/check")
    public Result<Boolean> check(@RequestParam String houseKind, @RequestParam Long houseId) {
        return Result.success(favoriteService.check(SecurityUtils.getUserId(), houseKind, houseId));
    }

    /** 我的收藏（分页） */
    @GetMapping("/list")
    public Result<PageResult<PortalHouseVo>> list(@RequestParam(required = false) String houseKind, PageQuery query) {
        return Result.success(favoriteService.list(SecurityUtils.getUserId(), houseKind, query));
    }
}