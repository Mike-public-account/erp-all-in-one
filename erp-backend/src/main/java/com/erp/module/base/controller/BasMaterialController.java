package com.erp.module.base.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.erp.common.annotation.DataScope;
import com.erp.common.annotation.OperationLog;
import com.erp.common.annotation.RequirePermission;
import com.erp.common.result.R;
import com.erp.module.base.dto.BasMaterialSupplierDTO;
import com.erp.module.base.dto.SupplierBindDTO;
import com.erp.module.base.dto.MaterialBatchDTO;
import com.erp.module.base.dto.MaterialPageDTO;
import com.erp.module.base.dto.MaterialSaveDTO;
import com.erp.module.base.service.BasMaterialService;
import com.erp.module.base.service.BasMaterialSupplierService;
import com.erp.module.base.vo.BasMaterialSupplierVO;
import com.erp.module.base.vo.BasMaterialVO;
import com.erp.module.base.vo.MaterialPriceTrendVO;
import com.erp.module.base.vo.MaterialStockSummaryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/base/materials") // 修复：material → materials 匹配文档
@RequiredArgsConstructor
public class BasMaterialController {

    private final BasMaterialService materialService;
    private final BasMaterialSupplierService materialSupplierService;

    /**
     * 分页查询物料列表（统一/page规范，返回VO）
     */
    @GetMapping("/page")
    @RequirePermission("base:material:list")
    @DataScope(alias = "m", userIdColumn = "creator_id")
    public R<Page<BasMaterialVO>> page(@Valid MaterialPageDTO dto) {
        return R.ok(materialService.pageList(dto));
    }

    /**
     * 根据ID查询物料详情（统一/{id}标准接口）
     */
    @GetMapping("/{id}")
    @RequirePermission("base:material:list")
    @DataScope
    public R<BasMaterialVO> detail(@PathVariable Long id) {
        return R.ok(materialService.getDetail(id));
    }

    /**
     * 新增物料
     */
    @PostMapping
    @RequirePermission("base:material:add")
    @OperationLog(module = "基础档案", operation = "新增物料")
    public R<Long> add(@RequestBody @Valid MaterialSaveDTO dto) {
        Long id = materialService.addMaterial(dto);
        return R.ok(id);
    }

    /**
     * 修改物料
     */
    @PutMapping("/{id}")
    @RequirePermission("base:material:edit")
    @OperationLog(module = "基础档案", operation = "修改物料")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid MaterialSaveDTO dto) {
        materialService.updateMaterial(id, dto);
        return R.ok();
    }

    /**
     * 删除物料（逻辑删除）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("base:material:delete")
    @OperationLog(module = "基础档案", operation = "删除物料")
    public R<Void> delete(@PathVariable Long id) {
        materialService.deleteMaterial(id);
        return R.ok();
    }

    /**
     * 单物料库存汇总详情（修复路径匹配文档 /{id}/stock-summary）
     */
    @GetMapping("/{id}/stock-summary")
    @RequirePermission("base:material:list")
    @DataScope
    public R<MaterialStockSummaryVO> getStockSummary(@PathVariable Long id) {
        return R.ok(materialService.getStockSummary(id));
    }

    /**
     * 全量物料库存汇总列表
     */
    @GetMapping("/stock/all")
    @RequirePermission("base:material:stock")
    public R<List<MaterialStockSummaryVO>> getAllStockSummary(@Valid MaterialPageDTO dto) {
        return R.ok(materialService.getAllStockSummary(dto));
    }

    /**
     * 批量新增/修改物料
     */
    @PostMapping("/batch")
    @RequirePermission("base:material:batch")
    @OperationLog(module = "基础档案", operation = "批量维护物料")
    public R<Void> batchSave(@RequestBody @Valid MaterialBatchDTO batchDTO) {
        materialService.batchSaveOrUpdate(batchDTO);
        return R.ok();
    }

    /**
     * Excel导入物料
     */
    @PostMapping("/import")
    @RequirePermission("base:material:import")
    @OperationLog(module = "基础档案", operation = "物料Excel导入")
    public R<Void> importExcel(@RequestParam("file") MultipartFile file) throws Exception {
        materialService.importExcel(file);
        return R.ok();
    }

    /**
     * Excel导出物料
     */
    @GetMapping("/export")
    @RequirePermission("base:material:export")
    @OperationLog(module = "基础档案", operation = "物料导出")
    public void export(@Valid MaterialPageDTO dto, HttpServletResponse response) throws IOException {
        materialService.exportExcel(dto, response);
    }

    /**
     * 查询物料的所有供货供应商
     */
    @GetMapping("/{id}/suppliers")
    @RequirePermission("base:material:list")
    public R<List<BasMaterialSupplierVO>> listSuppliers(@PathVariable Long id) {
        return R.ok(materialSupplierService.listSupplierByMaterialId(id));
    }

    /**
     * 绑定供应商到物料（批量）
     */
    @PutMapping("/{id}/suppliers")
    @RequirePermission("base:material:edit")
    @OperationLog(module = "基础档案", operation = "绑定物料供应商")
    public R<Void> bindSuppliers(@PathVariable Long id, @RequestBody @Valid SupplierBindDTO dto) {
        materialSupplierService.saveMaterialSupplier(id, dto.getList());
        return R.ok();
    }

    /**
     * 获取物料价格趋势（从采购订单历史计算）
     */
    @GetMapping("/{id}/price-trend")
    @RequirePermission("base:material:list")
    public R<List<MaterialPriceTrendVO>> getPriceTrend(@PathVariable Long id) {
        return R.ok(materialService.getPriceTrend(id));
    }
}