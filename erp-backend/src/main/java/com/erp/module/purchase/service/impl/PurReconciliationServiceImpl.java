package com.erp.module.purchase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.OrderNoUtil;
import com.erp.module.purchase.dto.PurReconciliationDTO;
import com.erp.module.purchase.dto.PurReconciliationQueryDTO;
import com.erp.module.purchase.entity.PurOrderItem;
import com.erp.module.purchase.entity.PurReconciliation;
import com.erp.module.purchase.entity.PurReconciliationItem;
import com.erp.module.purchase.mapper.PurOrderItemMapper;
import com.erp.module.purchase.mapper.PurReconciliationItemMapper;
import com.erp.module.purchase.mapper.PurReconciliationMapper;
import com.erp.module.purchase.service.PurReconciliationService;
import com.erp.module.purchase.vo.PurOrderItemVO;
import com.erp.module.purchase.vo.PurReconciliationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurReconciliationServiceImpl extends ServiceImpl<PurReconciliationMapper, PurReconciliation> implements PurReconciliationService {

    private final PurReconciliationMapper reconciliationMapper;
    private final PurReconciliationItemMapper reconciliationItemMapper;
    private final PurOrderItemMapper orderItemMapper;

    /**
     * 分页查询对账列表
     */
    @Override
    public Page<PurReconciliationVO> pageList(PurReconciliationQueryDTO dto) {
        Page<PurReconciliation> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<PurReconciliation> wrapper = new LambdaQueryWrapper<>();
        // 逻辑删除过滤
        wrapper.eq(PurReconciliation::getIsDeleted, 0);
        // 供应商筛选
        if (dto.getSupplierId() != null) {
            wrapper.eq(PurReconciliation::getSupplierId, dto.getSupplierId());
        }
        // 状态筛选
        if (dto.getReconcileStatus() != null) {
            wrapper.eq(PurReconciliation::getReconcileStatus, dto.getReconcileStatus());
        }
        // 周期时间筛选
        if (dto.getStartDate() != null) {
            wrapper.ge(PurReconciliation::getEndTime, dto.getStartDate());
        }
        if (dto.getEndDate() != null) {
            wrapper.le(PurReconciliation::getStartTime, dto.getEndDate());
        }
        // 按创建时间倒序
        wrapper.orderByDesc(PurReconciliation::getCreateTime);
        Page<PurReconciliation> dataPage = reconciliationMapper.selectPage(page, wrapper);
        // 转换VO
        Page<PurReconciliationVO> voPage = new Page<>(dataPage.getCurrent(), dataPage.getSize(), dataPage.getTotal());
        List<PurReconciliationVO> voList = dataPage.getRecords().stream().map(this::convertToVO).collect(Collectors.toList());
        voPage.setRecords(voList);
        return voPage;
    }

    /**
     * 新增对账（事务：主表+明细批量插入）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createReconciliation(PurReconciliationDTO dto) {
        List<Long> orderItemIdList = dto.getOrderItemIdList();
        if (CollectionUtils.isEmpty(orderItemIdList)) {
            throw new BusinessException("请选择需要对账的采购明细");
        }
        // 1. 生成对账单号
        String reconcileNo = OrderNoUtil.generateReconciliationNo();
        // 2. 构建主表
        PurReconciliation reconciliation = new PurReconciliation();
        reconciliation.setReconciliationNo(reconcileNo);
        reconciliation.setSupplierId(dto.getSupplierId());
        reconciliation.setStartTime(dto.getStartTime());
        reconciliation.setEndTime(dto.getEndTime());
        reconciliation.setPrepayDeduct(dto.getPrepayDeduct() == null ? BigDecimal.ZERO : dto.getPrepayDeduct());
        reconciliation.setDeductionAmount(dto.getDeductionAmount() == null ? BigDecimal.ZERO : dto.getDeductionAmount());
        // 计算总金额
        List<PurOrderItem> itemList = orderItemMapper.selectBatchIds(orderItemIdList);
        BigDecimal totalAmount = itemList.stream()
                .map(PurOrderItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        reconciliation.setTotalAmount(totalAmount);
        BigDecimal actualPay = totalAmount.subtract(reconciliation.getPrepayDeduct()).subtract(reconciliation.getDeductionAmount());
        reconciliation.setActualPayAmount(actualPay);
        reconciliation.setReconcileStatus(1); // 1草稿
        reconciliation.setOperatorId(dto.getOperatorId());
        reconciliation.setRemark(dto.getRemark());
        reconciliation.setIsDeleted(0);
        reconciliationMapper.insert(reconciliation);
        Long reconcileId = reconciliation.getId();
        // 3. 批量插入对账明细
        List<PurReconciliationItem> itemBatch = new ArrayList<>();
        for (PurOrderItem orderItem : itemList) {
            PurReconciliationItem ri = new PurReconciliationItem();
            ri.setReconciliationId(reconcileId);
            ri.setOrderId(orderItem.getOrderId());
            ri.setOrderItemId(orderItem.getId());
            ri.setMaterialId(orderItem.getMaterialId());
            ri.setArrivedQty(orderItem.getArrivedQty());
            ri.setUnitPrice(orderItem.getUnitPrice());
            ri.setAmount(orderItem.getAmount());
            ri.setTaxRate(orderItem.getTaxRate());
            ri.setRemark(orderItem.getRemark());
            itemBatch.add(ri);
        }
        reconciliationItemMapper.insertBatch(itemBatch);
    }

    /**
     * 编辑草稿对账（仅草稿状态可修改）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateReconciliation(Long id, PurReconciliationDTO dto) {
        PurReconciliation dbRec = reconciliationMapper.selectById(id);
        if (dbRec == null || dbRec.getIsDeleted() == 1) {
            throw new BusinessException("对账记录不存在");
        }
        // 仅草稿可编辑
        if (!dbRec.getReconcileStatus().equals(1)) {
            throw new BusinessException("已确认/已结清对账不可编辑");
        }
        List<Long> orderItemIdList = dto.getOrderItemIdList();
        if (CollectionUtils.isEmpty(orderItemIdList)) {
            throw new BusinessException("请选择需要对账的采购明细");
        }
        // 1. 删除原有明细
        LambdaQueryWrapper<PurReconciliationItem> delWrapper = new LambdaQueryWrapper<>();
        delWrapper.eq(PurReconciliationItem::getReconciliationId, id);
        reconciliationItemMapper.delete(delWrapper);
        // 2. 更新主表
        LambdaUpdateWrapper<PurReconciliation> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(PurReconciliation::getId, id);
        updateWrapper.set(PurReconciliation::getSupplierId, dto.getSupplierId());
        updateWrapper.set(PurReconciliation::getStartTime, dto.getStartTime());
        updateWrapper.set(PurReconciliation::getEndTime, dto.getEndTime());
        updateWrapper.set(PurReconciliation::getPrepayDeduct, dto.getPrepayDeduct() == null ? BigDecimal.ZERO : dto.getPrepayDeduct());
        updateWrapper.set(PurReconciliation::getDeductionAmount, dto.getDeductionAmount() == null ? BigDecimal.ZERO : dto.getDeductionAmount());
        updateWrapper.set(PurReconciliation::getRemark, dto.getRemark());
        // 重算总金额
        List<PurOrderItem> itemList = orderItemMapper.selectBatchIds(orderItemIdList);
        BigDecimal totalAmount = itemList.stream()
                .map(PurOrderItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prepay = dto.getPrepayDeduct() == null ? BigDecimal.ZERO : dto.getPrepayDeduct();
        BigDecimal deduct = dto.getDeductionAmount() == null ? BigDecimal.ZERO : dto.getDeductionAmount();
        BigDecimal actualPay = totalAmount.subtract(prepay).subtract(deduct);
        updateWrapper.set(PurReconciliation::getTotalAmount, totalAmount);
        updateWrapper.set(PurReconciliation::getActualPayAmount, actualPay);
        reconciliationMapper.update(null, updateWrapper);
        // 3. 新增新明细
        List<PurReconciliationItem> itemBatch = new ArrayList<>();
        for (PurOrderItem orderItem : itemList) {
            PurReconciliationItem ri = new PurReconciliationItem();
            ri.setReconciliationId(id);
            ri.setOrderId(orderItem.getOrderId());
            ri.setOrderItemId(orderItem.getId());
            ri.setMaterialId(orderItem.getMaterialId());
            ri.setArrivedQty(orderItem.getArrivedQty());
            ri.setUnitPrice(orderItem.getUnitPrice());
            ri.setAmount(orderItem.getAmount());
            ri.setTaxRate(orderItem.getTaxRate());
            ri.setRemark(orderItem.getRemark());
            itemBatch.add(ri);
        }
        reconciliationItemMapper.insertBatch(itemBatch);
    }

    /**
     * 删除对账（逻辑删除，仅草稿可删）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteReconciliation(Long id) {
        PurReconciliation dbRec = reconciliationMapper.selectById(id);
        if (dbRec == null || dbRec.getIsDeleted() == 1) {
            throw new BusinessException("对账记录不存在");
        }
        if (!dbRec.getReconcileStatus().equals(1)) {
            throw new BusinessException("已确认/已结清对账不可删除");
        }
        // 主表逻辑删除
        LambdaUpdateWrapper<PurReconciliation> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(PurReconciliation::getId, id)
                .set(PurReconciliation::getIsDeleted, 1);
        reconciliationMapper.update(null, updateWrapper);
        // 明细同步逻辑删除（若明细表有is_deleted，若无直接物理删除）
        LambdaQueryWrapper<PurReconciliationItem> delWrapper = new LambdaQueryWrapper<>();
        delWrapper.eq(PurReconciliationItem::getReconciliationId, id);
        reconciliationItemMapper.delete(delWrapper);
    }

    /**
     * 确认对账，状态改为2，锁定单据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReconciliation(Long reconcileId) {
        PurReconciliation dbRec = reconciliationMapper.selectById(reconcileId);
        if (dbRec == null || dbRec.getIsDeleted() == 1) {
            throw new BusinessException("对账记录不存在");
        }
        if (!dbRec.getReconcileStatus().equals(1)) {
            throw new BusinessException("仅草稿状态可确认对账");
        }
        LambdaUpdateWrapper<PurReconciliation> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(PurReconciliation::getId, reconcileId)
                .set(PurReconciliation::getReconcileStatus, 2)
                .set(PurReconciliation::getConfirmTime, LocalDateTime.now());
        reconciliationMapper.update(null, updateWrapper);
    }

    /**
     * 对账详情（携带明细）
     */
    @Override
    public PurReconciliationVO getDetail(Long id) {
        PurReconciliation rec = reconciliationMapper.selectById(id);
        if (rec == null || rec.getIsDeleted() == 1) {
            throw new BusinessException("对账记录不存在");
        }
        PurReconciliationVO vo = convertToVO(rec);
        // 查询明细
        LambdaQueryWrapper<PurReconciliationItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(PurReconciliationItem::getReconciliationId, id);
        List<PurReconciliationItem> itemList = reconciliationItemMapper.selectList(itemWrapper);
        vo.setItemList(itemList);
        return vo;
    }

    /**
     * 查询可对账的采购入库明细（弹窗数据源）
     * 条件：arrived_qty>0 且 未被任何对账绑定
     */
    @Override
    public List<PurOrderItemVO> queryAvailableOrderItem(PurReconciliationQueryDTO dto) {
        return orderItemMapper.selectAvailableReconcileItem(dto);
    }

    // ===================== 私有转换工具 =====================
    private PurReconciliationVO convertToVO(PurReconciliation entity) {
        PurReconciliationVO vo = new PurReconciliationVO();
        vo.setId(entity.getId());
        vo.setReconciliationNo(entity.getReconciliationNo());
        vo.setSupplierId(entity.getSupplierId());
        vo.setStartTime(entity.getStartTime());
        vo.setEndTime(entity.getEndTime());
        vo.setTotalAmount(entity.getTotalAmount());
        vo.setPrepayDeduct(entity.getPrepayDeduct());
        vo.setDeductionAmount(entity.getDeductionAmount());
        vo.setActualPayAmount(entity.getActualPayAmount());
        vo.setReconcileStatus(entity.getReconcileStatus());
        vo.setOperatorId(entity.getOperatorId());
        vo.setConfirmTime(entity.getConfirmTime());
        vo.setPayTime(entity.getPayTime());
        vo.setRemark(entity.getRemark());
        vo.setCreateTime(entity.getCreateTime());
        // supplierName、operatorName、itemList 需后续联查/单独赋值，此处基础映射完成
        return vo;
    }
}