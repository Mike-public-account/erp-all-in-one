package com.erp.module.purchase.controller;
import com.erp.common.annotation.OperationLog;
import com.erp.common.annotation.RequirePermission;
import com.erp.common.result.R;
import com.erp.module.purchase.dto.PurReconciliationDTO;
import com.erp.module.purchase.dto.PurReconciliationQueryDTO;
import com.erp.module.purchase.service.PurReconciliationService;
import com.erp.module.purchase.vo.PurOrderItemVO;
import com.erp.module.purchase.vo.PurReconciliationVO;
import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/purchase/reconciliation")
@RequiredArgsConstructor
public class PurReconciliationController {
    private final PurReconciliationService reconciliationService;

    /**
     * 对账分页列表
     */
    @GetMapping("/page")
    @RequirePermission("purchase:reconciliation:list")
    public R<Page<PurReconciliationVO>> page(PurReconciliationQueryDTO dto) {
        return R.ok(reconciliationService.pageList(dto));
    }

    /**
     * 新增对账
     */
    @PostMapping
    @RequirePermission("purchase:reconciliation:add")
    @OperationLog(module = "采购对账", operation = "生成供应商对账单")
    public R<Void> create(@RequestBody @Valid PurReconciliationDTO dto) {
        reconciliationService.createReconciliation(dto);
        return R.ok();
    }

    /**
     * 编辑草稿对账（仅草稿状态可编辑）
     */
    @PutMapping("/{id}")
    @RequirePermission("purchase:reconciliation:edit")
    @OperationLog(module = "采购对账", operation = "编辑对账单")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid PurReconciliationDTO dto) {
        reconciliationService.updateReconciliation(id, dto);
        return R.ok();
    }

    /**
     * 删除草稿对账（仅草稿状态可删除）
     */
    @DeleteMapping("/{id}")
    @RequirePermission("purchase:reconciliation:delete")
    @OperationLog(module = "采购对账", operation = "删除对账单")
    public R<Void> delete(@PathVariable Long id) {
        reconciliationService.deleteReconciliation(id);
        return R.ok();
    }

    /**
     * 确认对账
     */
    @PutMapping("/{id}/confirm")
    @RequirePermission("purchase:reconciliation:confirm")
    @OperationLog(module = "采购对账", operation = "确认对账完成")
    public R<Void> confirm(@PathVariable Long id) {
        reconciliationService.confirmReconciliation(id);
        return R.ok();
    }

    /**
     * 对账详情（包含关联明细）
     */
    @GetMapping("/{id}")
    public R<PurReconciliationVO> detail(@PathVariable Long id) {
        return R.ok(reconciliationService.getDetail(id));
    }

    /**
     * 【前端新增对账弹窗专用】查询可对账的采购入库明细
     * 路径匹配前端弹窗加载未对账入库单
     */
    @GetMapping("/query-available-order")
    public R<List<PurOrderItemVO>> queryAvailableOrder(PurReconciliationQueryDTO dto) {
        return R.ok(reconciliationService.queryAvailableOrderItem(dto));
    }
}