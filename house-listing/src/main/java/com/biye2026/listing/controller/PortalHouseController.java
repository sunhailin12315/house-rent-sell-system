package com.biye2026.listing.controller;

import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.listing.domain.dto.PortalHouseQuery;
import com.biye2026.listing.domain.vo.PortalContactVo;
import com.biye2026.listing.domain.vo.PortalHouseVo;
import com.biye2026.listing.service.PortalHouseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端门户房源控制器。
 * 公开只读接口：SecurityConfig 已放行搜索路径与两段式详情路径；
 * contact 为三段路径，不在放行范围，天然需登录。
 */
@RestController
@RequestMapping("/portal/houses")
public class PortalHouseController {

    @Autowired
    private PortalHouseService portalHouseService;

    /** 房源搜索（category=lease|sell 请求参数） */
    @GetMapping
    public Result<PageResult<PortalHouseVo>> list(@RequestParam String category, PortalHouseQuery query) {
        return Result.success(portalHouseService.page(category, query));
    }

    /** 房源详情（含多图与描述；手机号脱敏） */
    @GetMapping("/{category}/{id}")
    public Result<PortalHouseVo> detail(@PathVariable String category, @PathVariable Long id) {
        return Result.success(portalHouseService.detail(category, id));
    }

    /** 仅登录态：卖方 userId + 完整手机号（发起聊天 / 查看号码） */
    @GetMapping("/{category}/{id}/contact")
    public Result<PortalContactVo> contact(@PathVariable String category, @PathVariable Long id) {
        return Result.success(portalHouseService.contact(category, id));
    }
}