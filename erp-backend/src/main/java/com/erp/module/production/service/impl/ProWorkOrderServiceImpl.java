package com.erp.module.production.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.constant.GlobalConstant;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.OrderNoUtil;
import com.erp.common.utils.PageConvertUtil;
import com.erp.common.utils.SecurityUtil;
import com.erp.module.base.entity.BasMaterial;
import com.erp.module.base.entity.BasWarehouse;
import com.erp.module.base.mapper.BasMaterialMapper;
import com.erp.module.base.mapper.BasWarehouseMapper;
import com.erp.module.finance.service.CostCalcService;
import com.erp.module.inventory.dto.StockOccupyDTO;
import com.erp.module.inventory.entity.InvPreoccupy;
import com.erp.module.inventory.mapper.InvPreoccupyMapper;
import com.erp.module.inventory.service.StockService;
import com.erp.module.production.constant.ProductionOrderStatusEnum;
import com.erp.module.production.dto.WorkOrderFinishDTO;
import com.erp.module.production.dto.WorkOrderPageDTO;
import com.erp.module.production.dto.WorkOrderPickDTO;
import com.erp.module.production.dto.WorkOrderSaveDTO;
import com.erp.module.production.entity.ProWorkOrder;
import com.erp.module.production.entity.ProWorkOrderMaterial;
import com.erp.module.production.mapper.ProWorkOrderMapper;
import com.erp.module.production.mapper.ProWorkOrderMaterialMapper;
import com.erp.module.production.service.ProBomService;
import com.erp.module.sales.entity.SalOrder;
import com.erp.module.sales.mapper.SalOrderMapper;
import com.erp.module.production.service.ProWorkOrderService;
import com.erp.module.production.vo.BomVO;
import com.erp.module.production.vo.WorkOrderExportVO;
import com.erp.module.production.vo.WorkOrderMaterialVO;
import com.erp.module.production.vo.WorkOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
// 增加 implements ProWorkOrderService
public class ProWorkOrderServiceImpl extends ServiceImpl<ProWorkOrderMapper, ProWorkOrder> implements ProWorkOrderService {
    // 区分两类Mapper，彻底解决变量重名冲突
    private final ProWorkOrderMapper workOrderMapper;
    private final ProWorkOrderMaterialMapper orderMaterialMapper;
    private final ProBomService bomService;
    private final BasMaterialMapper basMaterialMapper;
    private final SalOrderMapper salOrderMapper;
    private final BasWarehouseMapper warehouseMapper;
    private final StockService stockService;
    private final InvPreoccupyMapper preoccupyMapper;
    private  final CostCalcService costCalcService;

    @Override
    public Page<WorkOrderVO> workOrderPage(WorkOrderPageDTO dto) {
        Page<ProWorkOrder> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<ProWorkOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dto.getWorkOrderNo())) {
            wrapper.like(ProWorkOrder::getWorkOrderNo, dto.getWorkOrderNo());
        }
        if (dto.getProductId() != null) {
            wrapper.eq(ProWorkOrder::getProductId, dto.getProductId());
        }
        if (dto.getOrderStatus() != null) {
            wrapper.eq(ProWorkOrder::getOrderStatus, dto.getOrderStatus());
        }
        wrapper.orderByDesc(ProWorkOrder::getCreateTime);
        Page<ProWorkOrder> entityPage = workOrderMapper.selectPage(page, wrapper);
        return PageConvertUtil.convert(entityPage, this::convertToVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createWorkOrder(WorkOrderSaveDTO dto) {
        // ====================== 1. 入参基础非空校验 ======================
        if (dto == null || dto.getProductId() == null || dto.getWarehouseId() == null || dto.getPlanQty() == null) {
            throw new BusinessException("成品、入库仓库、计划产量不能为空");
        }
        if (dto.getPlanQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("计划产量必须大于0");
        }

        // ====================== 2. 校验成品物料 ======================
        BasMaterial product = basMaterialMapper.selectById(dto.getProductId());
        if (product == null || GlobalConstant.DELETED.equals(product.getIsDeleted())) {
            throw new BusinessException("成品物料不存在或已删除");
        }
        final Integer MATERIAL_TYPE_FINISH = 3;
        if (!MATERIAL_TYPE_FINISH.equals(product.getMaterialType())) {
            throw new BusinessException("仅成品物料可创建生产工单");
        }

        // ====================== 3. 校验仓库 ======================
        BasWarehouse warehouse = warehouseMapper.selectById(dto.getWarehouseId());
        if (warehouse == null) {
            throw new BusinessException("入库仓库不存在");
        }

        // ====================== 4. 校验BOM配方 ======================
        List<BomVO> bomList = bomService.getBomByProductId(dto.getProductId());
        if (bomList.isEmpty()) {
            throw new BusinessException("该成品未配置BOM配方，无法创建工单");
        }

        // ====================== 5. 组装工单主表 ======================
        String orderNo = OrderNoUtil.generate("WO");
        ProWorkOrder order = BeanUtil.copyProperties(dto, ProWorkOrder.class);
        order.setWorkOrderNo(orderNo);
        order.setOrderStatus(ProductionOrderStatusEnum.PENDING_PRODUCE.getCode());
        // 补全创建人，解决creator_id无默认值报错
        Long loginUserId = SecurityUtil.getUserId();
        order.setCreatorId(loginUserId);
        save(order);
        Long orderId = order.getId();
        BigDecimal totalMaterialCost = BigDecimal.ZERO;

        // ====================== 6. 循环生成工单原料明细（核心修改：替换成本获取逻辑） ======================
        final int SCALE_NUM = 4;
        for (BomVO bom : bomList) {
            BigDecimal lossRate = bom.getLossRate() == null ? BigDecimal.ZERO : bom.getLossRate();
            BigDecimal baseUseQty = dto.getPlanQty().multiply(bom.getPerUnitQty());
            BigDecimal lossFactor = BigDecimal.ONE.add(lossRate.divide(new BigDecimal("100"), SCALE_NUM, RoundingMode.HALF_UP));
            BigDecimal requireQty = baseUseQty.multiply(lossFactor).setScale(SCALE_NUM, RoundingMode.HALF_UP);

            // 校验原料是否存在
            BasMaterial rawMaterial = basMaterialMapper.selectById(bom.getRawMaterialId());
            if (rawMaterial == null || GlobalConstant.DELETED.equals(rawMaterial.getIsDeleted())) {
                throw new BusinessException("BOM中原料ID:" + bom.getRawMaterialId() + " 不存在或已删除，请BOM维护人员新增物料档案后再配置BOM");
            }

            // ========== 关键修改：删除 rawMaterial.getAvgCost()，调用实时加权成本方法 ==========
            BigDecimal unitCost = costCalcService.getRealtimeCost(bom.getRawMaterialId());
            BigDecimal itemTotalCost = requireQty.multiply(unitCost).setScale(2, RoundingMode.HALF_UP);

            // 插入工单原料明细（unit_cost、total_cost固化存入pro_work_order_material）
            ProWorkOrderMaterial item = new ProWorkOrderMaterial();
            item.setWorkOrderId(orderId);
            item.setMaterialId(bom.getRawMaterialId());
            item.setPlanQty(requireQty);
            item.setActualQty(BigDecimal.ZERO);
            item.setUnitCost(unitCost);
            item.setTotalCost(itemTotalCost);
            item.setStatus(0); // 0待领料
            orderMaterialMapper.insert(item);

            // 预占原料库存（原料和半成品需要预占）
            if (rawMaterial.getMaterialType() == 1 || rawMaterial.getMaterialType() == 2) {
                StockOccupyDTO occupyDTO = new StockOccupyDTO();
                occupyDTO.setMaterialId(bom.getRawMaterialId());
                occupyDTO.setWarehouseId(order.getWarehouseId());
                occupyDTO.setQty(requireQty);
                occupyDTO.setRefType("PRO_WORK_ORDER");
                occupyDTO.setRefId(orderId);
                stockService.preOccupy(occupyDTO);
            }

            totalMaterialCost = totalMaterialCost.add(itemTotalCost);
        }

        // ====================== 7. 更新工单总成本 ======================
        order.setTotalMaterialCost(totalMaterialCost);
        updateById(order);

        return orderId;
    }

    @Override
    public WorkOrderVO getOrderDetail(Long id) {
        ProWorkOrder order = getById(id);
        if (order == null) {
            throw new BusinessException("工单不存在");
        }
        return convertToVO(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pickMaterial(WorkOrderPickDTO dto) {
        ProWorkOrder order = getById(dto.getWorkOrderId());
        if (!order.getOrderStatus().equals(ProductionOrderStatusEnum.PENDING_PRODUCE.getCode())) {
            throw new BusinessException("仅待生产工单可领料");
        }

        // 修复：替换不存在的 selectByOrderId，使用MP条件查询
        LambdaQueryWrapper<ProWorkOrderMaterial> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProWorkOrderMaterial::getWorkOrderId, dto.getWorkOrderId());
        List<ProWorkOrderMaterial> materialList = orderMaterialMapper.selectList(wrapper);

        // 循环更新实际领料并扣减库存
        for (WorkOrderPickDTO.PickItem pickItem : dto.getItemList()) {
            ProWorkOrderMaterial item = materialList.stream()
                    .filter(m -> m.getMaterialId().equals(pickItem.getRawMaterialId()))
                    .findFirst().orElseThrow(() -> new BusinessException("工单无此原料BOM"));

            if (pickItem.getPickQty().compareTo(item.getPlanQty()) > 0) {
                throw new BusinessException("领料数量不可超过应领数量");
            }

            // 调用库存出库（stockOut传入正数，内部转为负数调用updateStock）
            stockService.stockOut(
                    pickItem.getRawMaterialId(),
                    order.getWarehouseId(),
                    pickItem.getPickQty(),
                    "PRO_WORK_ORDER",
                    order.getId(),
                    SecurityUtil.getUserId()
            );

            item.setActualQty(pickItem.getPickQty());
            item.setStatus(1);
            // 替换为Mapper更新明细记录
            orderMaterialMapper.updateById(item);
        }

        // 工单状态改为生产中
        order.setOrderStatus(ProductionOrderStatusEnum.PRODUCING.getCode());
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishWorkOrder(WorkOrderFinishDTO dto) {
        ProWorkOrder order = getById(dto.getWorkOrderId());
        if (!order.getOrderStatus().equals(ProductionOrderStatusEnum.PRODUCING.getCode())) {
            throw new BusinessException("仅生产中工单可完工");
        }
        // 修复除零异常，增加判断
        if (dto.getActualQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("完工入库数量必须大于0");
        }

        // 修复1：替换不存在的 selectByOrderId
        LambdaQueryWrapper<ProWorkOrderMaterial> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProWorkOrderMaterial::getWorkOrderId, dto.getWorkOrderId());

        // 加权计算单件原料成本
        BigDecimal unitCost = order.getTotalMaterialCost()
                .divide(dto.getActualQty(), 6, RoundingMode.HALF_UP);

        // 修复3：方法名purchaseIn，补齐全部参数 refType、refId
        stockService.purchaseIn(
                order.getProductId(),
                order.getWarehouseId(),
                dto.getActualQty(),
                unitCost,
                "PRO_WORK_ORDER",
                order.getId(),
                null,
                order.getCreatorId()
        );

        // 释放生产工单的预占库存（如果有剩余未领料的部分）
        stockService.releasePreoccupyByRef(order.getId(), "PRO_WORK_ORDER");

        // 更新工单
        order.setActualQty(dto.getActualQty());
        order.setOrderStatus(ProductionOrderStatusEnum.ALL_FINISH.getCode());
        order.setActualEndTime(LocalDateTime.now());
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelWorkOrder(Long orderId) {
        ProWorkOrder order = getById(orderId);
        if (!order.getOrderStatus().equals(ProductionOrderStatusEnum.PENDING_PRODUCE.getCode())) {
            throw new BusinessException("仅待生产工单可取消");
        }
        // 释放工单预占库存
        stockService.releasePreoccupyByRef(orderId, "PRO_WORK_ORDER");

        order.setOrderStatus(ProductionOrderStatusEnum.CANCEL.getCode());
        updateById(order);
    }

    /** 实体转VO，全部字段与数据库实体对齐 */
    private WorkOrderVO convertToVO(ProWorkOrder order) {
        WorkOrderVO vo = BeanUtil.copyProperties(order, WorkOrderVO.class);
        // 成品物料信息
        BasMaterial product = basMaterialMapper.selectById(order.getProductId());
        if (product != null) {
            vo.setProductName(product.getMaterialName());
            vo.setProductCode(product.getMaterialCode());
        }
        // 仓库名称
        BasWarehouse warehouse = warehouseMapper.selectById(order.getWarehouseId());
        if (warehouse != null) vo.setWarehouseName(warehouse.getWarehouseName());
        // 来源销售单号（数据库不存在该字段，需关联查询）
        if (order.getSaleOrderId() != null) {
            SalOrder saleOrder = salOrderMapper.selectById(order.getSaleOrderId());
            if (saleOrder != null) vo.setSaleOrderNo(saleOrder.getOrderNo());
        }
        // 状态文本匹配枚举
        for (ProductionOrderStatusEnum status : ProductionOrderStatusEnum.values()) {
            if (status.getCode().equals(order.getOrderStatus())) {
                vo.setStatusText(status.getText());
                break;
            }
        }

        // 修复：替换不存在 selectByOrderId，使用MP条件查询
        LambdaQueryWrapper<ProWorkOrderMaterial> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProWorkOrderMaterial::getWorkOrderId, order.getId());
        List<ProWorkOrderMaterial> rawList = orderMaterialMapper.selectList(wrapper);

        List<WorkOrderMaterialVO> materialVOList = rawList.stream().map(raw -> {
            WorkOrderMaterialVO mVo = new WorkOrderMaterialVO();
            // 手动映射字段（实体字段与VO字段名称不一致）
            mVo.setId(raw.getId());
            mVo.setRawMaterialId(raw.getMaterialId());
            mVo.setRequireQty(raw.getPlanQty());
            mVo.setPickQty(raw.getActualQty());
            mVo.setUnitCost(raw.getUnitCost());
            mVo.setTotalCost(raw.getTotalCost());
            mVo.setPickStatus(raw.getStatus());
            
            // 原料信息
            BasMaterial rawMat = basMaterialMapper.selectById(raw.getMaterialId());
            if (rawMat != null) {
                mVo.setRawMaterialName(rawMat.getMaterialName());
                mVo.setRawMaterialCode(rawMat.getMaterialCode());
            }
            
            // 状态文本
            mVo.setPickStatusText(raw.getStatus() == 0 ? "未领料" : "已领料");
            return mVo;
        }).collect(Collectors.toList());
        vo.setMaterialList(materialVOList);
        return vo;
    }
    @Override
    public List<WorkOrderExportVO> exportWorkOrder(WorkOrderPageDTO dto) {
        LambdaQueryWrapper<ProWorkOrder> wrapper = new LambdaQueryWrapper<>();

        // 工单编号模糊
        if (StringUtils.hasText(dto.getWorkOrderNo())) {
            wrapper.like(ProWorkOrder::getWorkOrderNo, dto.getWorkOrderNo());
        }
        // 产品ID
        if (dto.getProductId() != null) {
            wrapper.eq(ProWorkOrder::getProductId, dto.getProductId());
        }
        // 工单状态
        if (dto.getOrderStatus() != null) {
            wrapper.eq(ProWorkOrder::getOrderStatus, dto.getOrderStatus());
        }
        // 创建时间区间
        if (dto.getStartTime() != null && dto.getEndTime() != null) {
            wrapper.between(ProWorkOrder::getCreateTime, dto.getStartTime(), dto.getEndTime());
        } else if (dto.getStartTime() != null) {
            wrapper.ge(ProWorkOrder::getCreateTime, dto.getStartTime());
        } else if (dto.getEndTime() != null) {
            wrapper.le(ProWorkOrder::getCreateTime, dto.getEndTime());
        }

        wrapper.orderByDesc(ProWorkOrder::getCreateTime);
        List<ProWorkOrder> list = baseMapper.selectList(wrapper);
        return BeanUtil.copyToList(list, WorkOrderExportVO.class);
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchCancelWorkOrder(List<Long> orderIdList) {
        LambdaUpdateWrapper<ProWorkOrder> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(ProWorkOrder::getId, orderIdList)
                .set(ProWorkOrder::getOrderStatus, 4);
        baseMapper.update(null, updateWrapper);

        List<InvPreoccupy> preList = preoccupyMapper.selectByRefIds("PRO_WORK_ORDER", orderIdList);
        for (InvPreoccupy pre : preList) {
            stockService.releaseOccupy(pre);
        }

        List<Long> materialIds = preList.stream()
                .map(InvPreoccupy::getMaterialId)
                .distinct()
                .toList();
        for (Long mid : materialIds) {
            stockService.syncMaterialStockCache(basMaterialMapper.selectById(mid));
        }
    }
}