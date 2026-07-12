package com.erp.module.purchase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.erp.module.purchase.dto.PurReconciliationDTO;
import com.erp.module.purchase.dto.PurReconciliationQueryDTO;
import com.erp.module.purchase.vo.PurOrderItemVO;
import com.erp.module.purchase.vo.PurReconciliationVO;

import java.util.List;

public interface PurReconciliationService {
    // 分页列表
    Page<PurReconciliationVO> pageList(PurReconciliationQueryDTO dto);
    // 新增对账（主表+明细批量插入）
    void createReconciliation(PurReconciliationDTO dto);
    // 编辑草稿对账
    void updateReconciliation(Long id, PurReconciliationDTO dto);
    // 删除草稿对账（逻辑删除主表+级联删除明细）
    void deleteReconciliation(Long id);
    // 确认对账（修改状态为2，锁定单据不可编辑）
    void confirmReconciliation(Long id);
    // 查询对账详情（带明细）
    PurReconciliationVO getDetail(Long id);
    // 弹窗查询可对账入库明细（核心：解决新增弹窗无数据）
    List<PurOrderItemVO> queryAvailableOrderItem(PurReconciliationQueryDTO dto);
}