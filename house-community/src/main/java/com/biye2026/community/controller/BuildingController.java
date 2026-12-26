package com.biye2026.community.controller;

import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.community.domain.Building;
import com.biye2026.community.domain.dto.BuildingQuery;
import com.biye2026.community.service.BuildingService;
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
 * 楼栋管理控制器。
 */
@RestController
@RequestMapping("/community/building")
public class BuildingController {

    @Autowired
    private BuildingService buildingService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('community:building:list')")
    public Result<PageResult<Building>> list(BuildingQuery query) {
        IPage<Building> page = buildingService.selectBuildingPage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    /** 某小区下的楼栋（级联下拉，登录即可） */
    @GetMapping("/listByCommunity/{communityId}")
    public Result<List<Building>> listByCommunity(@PathVariable Long communityId) {
        return Result.success(buildingService.selectByCommunityId(communityId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('community:building:query')")
    public Result<Building> get(@PathVariable Long id) {
        return Result.success(buildingService.getById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('community:building:add')")
    @Log(title = "楼栋管理", businessType = BusinessType.INSERT)
    public Result<Void> add(@RequestBody Building building) {
        buildingService.insertBuilding(building);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('community:building:edit')")
    @Log(title = "楼栋管理", businessType = BusinessType.UPDATE)
    public Result<Void> edit(@RequestBody Building building) {
        buildingService.updateBuilding(building);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('community:building:remove')")
    @Log(title = "楼栋管理", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        buildingService.deleteBuildingByIds(ids);
        return Result.success();
    }
}