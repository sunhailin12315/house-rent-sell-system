package com.biye2026.community.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.biye2026.common.core.domain.PageQuery;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.community.domain.Community;
import com.biye2026.community.service.CommunityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * C 端门户小区控制器（公开只读接口，SecurityConfig 已对 /portal/communities 放行）。
 * 小区信息属公开营销数据（名称/区域/配套/建成年代），无敏感字段。
 */
@RestController
@RequestMapping("/portal/communities")
public class PortalCommunityController {

    @Autowired
    private CommunityService communityService;

    /** 小区列表（keyword 模糊匹配名称/区域） */
    @GetMapping
    public Result<PageResult<Community>> list(@RequestParam(required = false) String keyword, PageQuery query) {
        LambdaQueryWrapper<Community> w = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) {
            String kw = keyword.trim();
            w.and(x -> x.like(Community::getName, kw).or().like(Community::getRegion, kw));
        }
        w.orderByAsc(Community::getId);
        IPage<Community> page = communityService.page(PageUtil.initMpPage(query), w);
        return Result.success(PageUtil.toPageResult(page));
    }

    /** 小区详情 */
    @GetMapping("/{id}")
    public Result<Community> detail(@PathVariable Long id) {
        Community c = communityService.getById(id);
        if (c == null) {
            throw new BusinessException("小区不存在");
        }
        return Result.success(c);
    }
}