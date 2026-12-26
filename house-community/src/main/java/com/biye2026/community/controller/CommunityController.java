package com.biye2026.community.controller;

import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.community.domain.Community;
import com.biye2026.community.domain.dto.CommunityQuery;
import com.biye2026.community.service.CommunityService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小区管理控制器。
 */
@RestController
@RequestMapping("/community")
public class CommunityController {

    @Autowired
    private CommunityService communityService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('community:community:list')")
    public Result<PageResult<Community>> list(CommunityQuery query) {
        IPage<Community> page = communityService.selectCommunityPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    /** 全部小区（房源表单等下拉用，登录即可） */
    @GetMapping("/all")
    public Result<List<Community>> all() {
        return Result.success(communityService.selectCommunityListAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('community:community:query')")
    public Result<Community> get(@PathVariable Long id) {
        return Result.success(communityService.getById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('community:community:add')")
    @Log(title = "小区管理", businessType = BusinessType.INSERT)
    public Result<Void> add(@RequestBody Community community) {
        communityService.insertCommunity(community);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('community:community:edit')")
    @Log(title = "小区管理", businessType = BusinessType.UPDATE)
    public Result<Void> edit(@RequestBody Community community) {
        communityService.updateCommunity(community);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('community:community:remove')")
    @Log(title = "小区管理", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        communityService.deleteCommunityByIds(ids);
        return Result.success();
    }
}