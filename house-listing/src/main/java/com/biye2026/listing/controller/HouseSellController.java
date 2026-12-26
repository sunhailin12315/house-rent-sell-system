package com.biye2026.listing.controller;

import com.alibaba.excel.EasyExcel;
import com.biye2026.common.annotation.Log;
import com.biye2026.common.core.domain.PageResult;
import com.biye2026.common.core.domain.Result;
import com.biye2026.common.enums.BusinessType;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.listing.domain.HouseImage;
import com.biye2026.listing.domain.HouseSell;
import com.biye2026.listing.domain.dto.HouseImageBody;
import com.biye2026.listing.domain.dto.HouseSellExcel;
import com.biye2026.listing.domain.dto.HouseSellQuery;
import com.biye2026.listing.service.HouseImageService;
import com.biye2026.listing.service.HouseSellService;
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
 * 售房房源控制器：CRUD、Excel 导入导出、多图管理。
 * 上下架/已售状态由订单支付流程驱动（type 字段），此处不设 changeStatus。
 */
@RestController
@RequestMapping("/listing/sell")
public class HouseSellController {

    @Autowired
    private HouseSellService sellService;
    @Autowired
    private HouseImageService imageService;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('listing:sell:list')")
    public Result<PageResult<HouseSell>> list(HouseSellQuery query) {
        IPage<HouseSell> page = sellService.selectHousePage(query);
        return Result.success(PageUtil.toPageResult(page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('listing:sell:query')")
    public Result<HouseSell> get(@PathVariable Long id) {
        return Result.success(sellService.selectHouseById(id));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('listing:sell:add')")
    @Log(title = "售房房源", businessType = BusinessType.INSERT)
    public Result<Void> add(@RequestBody HouseSell house) {
        sellService.insertHouse(house);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('listing:sell:edit')")
    @Log(title = "售房房源", businessType = BusinessType.UPDATE)
    public Result<Void> edit(@RequestBody HouseSell house) {
        sellService.updateHouse(house);
        return Result.success();
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@ss.hasPermi('listing:sell:remove')")
    @Log(title = "售房房源", businessType = BusinessType.DELETE)
    public Result<Void> remove(@PathVariable Long[] ids) {
        sellService.deleteHouseByIds(ids);
        return Result.success();
    }

    @PostMapping("/import")
    @PreAuthorize("@ss.hasPermi('listing:sell:import')")
    @Log(title = "售房房源", businessType = BusinessType.IMPORT)
    public Result<String> importData(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传Excel文件");
        }
        String name = file.getOriginalFilename();
        if (name == null || !(name.toLowerCase().endsWith(".xlsx") || name.toLowerCase().endsWith(".xls"))) {
            throw new BusinessException("仅支持 .xlsx / .xls 文件");
        }
        List<HouseSellExcel> rows;
        try (InputStream in = file.getInputStream()) {
            rows = EasyExcel.read(in).head(HouseSellExcel.class).sheet().doReadSync();
        }
        return Result.success(sellService.importHouse(rows));
    }

    @GetMapping("/export")
    @PreAuthorize("@ss.hasPermi('listing:sell:export')")
    @Log(title = "售房房源", businessType = BusinessType.EXPORT)
    public void export(HttpServletResponse response, HouseSellQuery query) throws IOException {
        List<HouseSellExcel> list = sellService.exportList(query);
        writeExcel(response, list, "售房房源");
    }

    // ---------------- 多图管理 ----------------

    @GetMapping("/images")
    @PreAuthorize("@ss.hasPermi('listing:sell:query')")
    public Result<List<HouseImage>> images(@RequestParam Long houseId) {
        return Result.success(imageService.listByHouse(houseId, "sell"));
    }

    @PostMapping("/images")
    @PreAuthorize("@ss.hasPermi('listing:sell:edit')")
    @Log(title = "售房房源图片", businessType = BusinessType.UPDATE)
    public Result<Void> saveImages(@Valid @RequestBody HouseImageBody body) {
        imageService.replaceImages(body.getHouseId(), "sell", body.getUrls());
        return Result.success();
    }

    @DeleteMapping("/images/{id}")
    @PreAuthorize("@ss.hasPermi('listing:sell:edit')")
    @Log(title = "售房房源图片", businessType = BusinessType.DELETE)
    public Result<Void> deleteImage(@PathVariable Long id) {
        imageService.removeById(id);
        return Result.success();
    }

    static void writeExcel(HttpServletResponse response, List<?> list, String sheetName) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String fileName = URLEncoder.encode(sheetName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment; filename*=utf-8''" + fileName + ".xlsx");
        if (list.isEmpty()) {
            throw new BusinessException("导出数据为空");
        }
        EasyExcel.write(response.getOutputStream(), list.get(0).getClass()).sheet(sheetName).doWrite(list);
    }
}