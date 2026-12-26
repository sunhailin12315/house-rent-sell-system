package com.biye2026.listing.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.listing.domain.HouseImage;
import com.biye2026.listing.domain.HouseLease;
import com.biye2026.listing.domain.dto.HouseImageBody;
import com.biye2026.listing.domain.dto.HouseLeaseExcel;
import com.biye2026.listing.domain.dto.HouseLeaseQuery;
import com.biye2026.listing.domain.dto.HouseStatusBody;
import com.biye2026.listing.service.HouseImageService;
import com.biye2026.listing.service.HouseLeaseService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 租房房源控制器：CRUD、上下架、Excel 导入导出、多图管理。
 */
@RestController
@RequestMapping("/listing/lease")
public class HouseLeaseController {

    @Autowired
    private HouseLeaseService leaseService;
    @Autowired
    private HouseImageService imageService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('listing:lease:list')")
    public Result<PageResult<HouseLease>> list(HouseLeaseQuery query) {
        IPage<HouseLease> page = leaseService.selectHousePage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('listing:lease:query')")
    public Result<HouseLease> get(@PathVariable Long id) {
        return Result.success(leaseService.selectHouseById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('listing:lease:add')")
    @Log(title = "租房房源", businessType = BusinessType.INSERT)
    public Result<Void> add(@RequestBody HouseLease house) {
        leaseService.insertHouse(house);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('listing:lease:edit')")
    @Log(title = "租房房源", businessType = BusinessType.UPDATE)
    public Result<Void> edit(@RequestBody HouseLease house) {
        leaseService.updateHouse(house);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('listing:lease:remove')")
    @Log(title = "租房房源", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        leaseService.deleteHouseByIds(ids);
        return Result.success();
    }

    /** 上下架（1上架 <-> 3下架） */
    @PutMapping("/changeStatus")
    @PreAuthorize("@ss.hasPermi('listing:lease:status')")
    @Log(title = "租房房源", businessType = BusinessType.UPDATE)
    public Result<Void> changeStatus(@Valid @RequestBody HouseStatusBody body) {
        leaseService.changeStatus(body.getId(), body.getStatus());
        return Result.success();
    }

    /** Excel 导入（整表校验，全部通过才落库） */
    @PostMapping("/import")
    @PreAuthorize("@ss.hasPermi('listing:lease:import')")
    @Log(title = "租房房源", businessType = BusinessType.IMPORT)
    public Result<String> importData(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传Excel文件");
        }
        String name = file.getOriginalFilename();
        if (name == null || !(name.toLowerCase().endsWith(".xlsx") || name.toLowerCase().endsWith(".xls"))) {
            throw new BusinessException("仅支持 .xlsx / .xls 文件");
        }
        List<HouseLeaseExcel> rows;
        try (InputStream in = file.getInputStream()) {
            rows = EasyExcel.read(in).head(HouseLeaseExcel.class).sheet().doReadSync();
        }
        return Result.success(leaseService.importHouse(rows));
    }

    /** Excel 导出（按当前查询条件） */
    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('listing:lease:export')")
    @Log(title = "租房房源", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response, HouseLeaseQuery query) throws IOException {
        List<HouseLeaseExcel> list = leaseService.exportList(query);
        writeExcel(response, list, "租房房源");
    }

    // ---------------- 多图管理 ----------------

    @GetMapping("/images")
    @PreAuthorize("@ss.hasPermi('listing:lease:query')")
    public Result<List<HouseImage>> images(@RequestParam Long houseId) {
        return Result.success(imageService.listByHouse(houseId, "lease"));
    }

    @PostMapping("/images")
    @PreAuthorize("@ss.hasPermi('listing:lease:edit')")
    @Log(title = "租房房源图片", businessType = BusinessType.UPDATE)
    public Result<Void> saveImages(@Valid @RequestBody HouseImageBody body) {
        imageService.replaceImages(body.getHouseId(), "lease", body.getUrls());
        return Result.success();
    }

    @DeleteMapping("/images/{id}")
    @PreAuthorize("@ss.hasPermi('listing:lease:edit')")
    @Log(title = "租房房源图片", businessType = BusinessType.DELETE)
    public Result<Void> deleteImage(@PathVariable Long id) {
        imageService.removeById(id);
        return Result.success();
    }

    static void writeExcel(HttpServletResponse response, List<?> list, String sheetName) throws IOException {
        if (list.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode(sheetName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        EasyExcel.write(response.getOutputStream(), list.get(0).getClass()).sheet(sheetName).doWrite(list);
    }
}