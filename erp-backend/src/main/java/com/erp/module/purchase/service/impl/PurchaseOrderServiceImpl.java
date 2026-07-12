package com.erp.module.purchase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.constant.OrderConstant;
import com.erp.common.constant.OrderStatusEnum;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.ExcelUtil;
import com.erp.common.utils.HaversineUtil;
import com.erp.common.utils.OrderNoUtil;
import com.erp.common.utils.PageConvertUtil;
import com.erp.common.utils.SecurityUtil;
import com.erp.module.base.entity.BasMaterial;
import com.erp.module.base.entity.BasSupplier;
import com.erp.module.base.entity.BasWarehouse;
import com.erp.module.base.mapper.BasWarehouseMapper;
import com.erp.module.base.service.BasMaterialService;
import com.erp.module.base.service.BasMaterialSupplierService;
import com.erp.module.base.service.BasSupplierService;
import com.erp.module.base.service.BasWarehouseService;
import com.erp.module.base.vo.BasMaterialSupplierVO;

import com.erp.module.inventory.service.StockService;
import com.erp.module.purchase.dto.PurOrderImportDTO;
import com.erp.module.purchase.dto.PurchaseCalcDTO;
import com.erp.module.purchase.dto.PurchaseOrderDTO;
import com.erp.module.purchase.dto.PurchasePageDTO;
import com.erp.module.purchase.dto.PurOrderItemCalcDTO;
import com.erp.module.purchase.entity.PurOrder;
import com.erp.module.purchase.entity.PurOrderItem;
import com.erp.module.purchase.mapper.PurOrderMapper;
import com.erp.module.purchase.mapper.PurOrderItemMapper;
import com.erp.module.purchase.service.PurchaseOrderService;
import com.erp.module.purchase.vo.PurchaseCalcVO;
import com.erp.module.purchase.vo.PurchaseOrderVO;
import com.erp.module.purchase.vo.PurOrderItemVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import com.erp.module.system.util.LoginUserUtil;

@Service
public class PurchaseOrderServiceImpl extends ServiceImpl<PurOrderMapper, PurOrder> implements PurchaseOrderService {

    @Resource
    private PurOrderItemMapper orderItemMapper;
    @Resource
    private BasSupplierService supplierService;
    @Resource
    private BasWarehouseService warehouseService;
    @Resource
    private BasMaterialService materialService;
    @Resource
    private BasMaterialSupplierService materialSupplierService;
    @Resource
    private BasWarehouseMapper basWarehouseMapper;
    @Resource
    private StockService stockService;

    @Value("${erp.purchase.approve-amount:10000}")
    private BigDecimal approveAmountThreshold;

    @Override
    public Page<PurchaseOrderVO> pageList(PurchasePageDTO dto) {
        LambdaQueryWrapper<PurOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PurOrder::getIsDeleted, 0);
        if (dto.getSupplierId() != null) {
            wrapper.eq(PurOrder::getSupplierId, dto.getSupplierId());
        }
        if (dto.getOrderStatus() != null) {
            wrapper.eq(PurOrder::getOrderStatus, dto.getOrderStatus());
        }
        if (StringUtils.hasText(dto.getOrderNo())) {
            wrapper.like(PurOrder::getOrderNo, dto.getOrderNo());
        }
        if (dto.getStartTime() != null) {
            wrapper.ge(PurOrder::getCreateTime, dto.getStartTime());
        }
        if (dto.getEndTime() != null) {
            wrapper.le(PurOrder::getCreateTime, dto.getEndTime());
        }
        wrapper.orderByDesc(PurOrder::getCreateTime);
        Page<PurOrder> entityPage = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        return PageConvertUtil.convertWithBeanUtils(entityPage, PurchaseOrderVO.class);
    }

    @Override
    public PurchaseOrderVO getDetail(Long id) {
        PurOrder order = getById(id);
        if (order == null || order.getIsDeleted() == 1) {
            throw new BusinessException("采购单不存在");
        }

        List<PurOrderItem> itemList = orderItemMapper.selectList(
                new LambdaQueryWrapper<PurOrderItem>()
                        .eq(PurOrderItem::getOrderId, id)
        );

        PurchaseOrderVO vo = new PurchaseOrderVO();
        BeanUtils.copyProperties(order, vo);

        List<PurOrderItemVO> itemVOList = itemList.stream().map(item -> {
            PurOrderItemVO itemVO = new PurOrderItemVO();
            BeanUtils.copyProperties(item, itemVO);
            BasMaterial material = materialService.getById(item.getMaterialId());
            if (material != null) {
                itemVO.setMaterialCode(material.getMaterialCode());
                itemVO.setMaterialName(material.getMaterialName());
                itemVO.setUnit(material.getUnit());
            }
            return itemVO;
        }).collect(Collectors.toList());

        vo.setItemList(itemVOList);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createOrder(PurchaseOrderDTO dto) {
        Long purchaserId = SecurityUtil.getUserId();
        BasSupplier supplier = supplierService.getById(dto.getSupplierId());
        if (supplier == null) {
            throw new BusinessException("供应商不存在");
        }
        BasWarehouse warehouse = warehouseService.getById(dto.getWarehouseId());
        if (warehouse == null) {
            throw new BusinessException("仓库不存在");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalQty = BigDecimal.ZERO;
        List<PurOrderItem> itemList = new ArrayList<>();

        for (PurchaseOrderDTO.Item itemDTO : dto.getItemList()) {
            BasMaterial material = materialService.getById(itemDTO.getMaterialId());
            if (material == null) {
                throw new BusinessException("物料ID:" + itemDTO.getMaterialId() + " 不存在");
            }

            BigDecimal unitPrice = itemDTO.getUnitPrice();
            if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("物料ID:" + itemDTO.getMaterialId() + " 单价不能为空");
            }

            BigDecimal amount = itemDTO.getPlanQty().multiply(unitPrice);
            totalAmount = totalAmount.add(amount);
            totalQty = totalQty.add(itemDTO.getPlanQty());

            PurOrderItem item = new PurOrderItem();
            BeanUtils.copyProperties(itemDTO, item);
            item.setUnitPrice(unitPrice);
            item.setAmount(amount);
            item.setArrivedQty(BigDecimal.ZERO);
            item.setShareFreight(BigDecimal.ZERO);
            item.setActualUnitCost(unitPrice);
            itemList.add(item);
        }

        BigDecimal freightAmount = dto.getFreightAmount() != null ? dto.getFreightAmount() : BigDecimal.ZERO;

        if (freightAmount.compareTo(BigDecimal.ZERO) > 0 && totalQty.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal freightPerUnit = freightAmount.divide(totalQty, 6, RoundingMode.HALF_UP);
            for (PurOrderItem item : itemList) {
                BigDecimal shareFreight = item.getPlanQty().multiply(freightPerUnit).setScale(4, RoundingMode.HALF_UP);
                item.setShareFreight(shareFreight);
                BigDecimal actualUnitCost = item.getUnitPrice().add(freightPerUnit).setScale(6, RoundingMode.HALF_UP);
                item.setActualUnitCost(actualUnitCost);
            }
        }

        double distance = HaversineUtil.calcDistanceKm(
                supplier.getLatitude().doubleValue(), supplier.getLongitude().doubleValue(),
                warehouse.getLatitude().doubleValue(), warehouse.getLongitude().doubleValue()
        );
        double hours = distance / 60.0 + 2.0;
        LocalDateTime estimatedArrival = LocalDateTime.now().plusMinutes((long) (hours * 60));
        long estimatedMinutes = ChronoUnit.MINUTES.between(LocalDateTime.now(), estimatedArrival);
        LocalDateTime timeoutTime = estimatedArrival.plusMinutes(estimatedMinutes);

        PurOrder order = new PurOrder();
        BeanUtils.copyProperties(dto, order);
        order.setOrderNo(OrderNoUtil.generatePurchaseNo());
        order.setTotalAmount(totalAmount);
        order.setFreightAmount(freightAmount);
        order.setOrderStatus(OrderStatusEnum.DRAFT.getCode());
        order.setPurchaserId(purchaserId);
        order.setEstimatedArrivalTime(estimatedArrival);
        order.setTimeoutTime(timeoutTime);
        save(order);

        for (PurOrderItem item : itemList) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }

        return order.getId();
    }

    @Override
    public void submitAudit(Long id) {
        PurOrder order = getById(id);
        if (order == null) {
            throw new BusinessException("采购单不存在");
        }
        if (!OrderStatusEnum.DRAFT.getCode().equals(order.getOrderStatus())) {
            throw new BusinessException("仅草稿状态可提交审批");
        }

        // 提交后始终进入待审批状态，等待人工审批
        order.setOrderStatus(OrderStatusEnum.AUDIT_PENDING.getCode());
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditOrder(Long id, Integer pass, String remark) {
        PurOrder order = getById(id);
        if (order == null) {
            throw new BusinessException("采购单不存在");
        }
        if (!OrderStatusEnum.AUDIT_PENDING.getCode().equals(order.getOrderStatus())) {
            throw new BusinessException("仅待审批状态可审批");
        }

        order.setApproveTime(LocalDateTime.now());
        order.setApproveRemark(remark);
        Long approverId = SecurityUtil.getUserId();
        order.setApproverId(approverId);

        if (pass == 1) {
            order.setOrderStatus(OrderStatusEnum.AUDIT_PASS.getCode());
        } else {
            order.setOrderStatus(OrderStatusEnum.CANCEL.getCode());
        }
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        PurOrder order = getById(id);
        if (order == null) {
            throw new BusinessException("采购单不存在");
        }
        if (OrderStatusEnum.ALL_COMPLETE.getCode().equals(order.getOrderStatus())) {
            throw new BusinessException("已全部入库的采购单不可取消");
        }

        stockService.releasePreoccupyByRef(id, "PUR_ORDER");

        order.setOrderStatus(OrderStatusEnum.CANCEL.getCode());
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receiptStock(Long id) {
        Long operatorId = SecurityUtil.getUserId();
        PurOrder order = getById(id);
        if (order == null) {
            throw new BusinessException("采购单不存在");
        }
        if (!OrderStatusEnum.AUDIT_PASS.getCode().equals(order.getOrderStatus())
                && !OrderStatusEnum.PART_COMPLETE.getCode().equals(order.getOrderStatus())) {
            throw new BusinessException("仅审批通过/部分入库状态可入库");
        }

        List<PurOrderItem> itemList = orderItemMapper.selectList(
                new LambdaQueryWrapper<PurOrderItem>().eq(PurOrderItem::getOrderId, id)
        );

        boolean allFull = true;
        for (PurOrderItem item : itemList) {
            BigDecimal remainQty = item.getPlanQty().subtract(item.getArrivedQty());
            if (remainQty.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal actualCost = item.getActualUnitCost() != null ? item.getActualUnitCost() : item.getUnitPrice();
            stockService.purchaseIn(
                    item.getMaterialId(),
                    order.getWarehouseId(),
                    remainQty,
                    actualCost,
                    "PUR_ORDER",
                    order.getId(),
                    item.getId(),
                    operatorId
            );

            item.setArrivedQty(item.getPlanQty());
            orderItemMapper.updateById(item);

            if (item.getArrivedQty().compareTo(item.getPlanQty()) < 0) {
                allFull = false;
            }
        }

        order.setOrderStatus(allFull ? OrderStatusEnum.ALL_COMPLETE.getCode() : OrderStatusEnum.PART_COMPLETE.getCode());
        order.setActualArrivalTime(LocalDateTime.now());
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importExcel(MultipartFile file) throws Exception {
        List<PurOrder> list = ExcelUtil.importExcel(file, PurOrder.class);
        saveBatch(list);
    }

    @Override
    public void exportExcel(HttpServletResponse response) throws IOException {
        List<PurOrder> list = list(new LambdaQueryWrapper<PurOrder>().eq(PurOrder::getIsDeleted, 0));
        ExcelUtil.export(list, PurOrder.class, "采购单列表.xlsx", response);
    }

    @Override
    public Page<PurchaseOrderVO> getTimeoutOrder(PurchasePageDTO dto) {
        LambdaQueryWrapper<PurOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PurOrder::getIsDeleted, 0);
        wrapper.lt(PurOrder::getTimeoutTime, LocalDateTime.now());
        if (dto.getSupplierId() != null) {
            wrapper.eq(PurOrder::getSupplierId, dto.getSupplierId());
        }
        wrapper.orderByDesc(PurOrder::getCreateTime);
        Page<PurOrder> entityPage = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        return PageConvertUtil.convertWithBeanUtils(entityPage, PurchaseOrderVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<PurOrder> importOrder(List<PurOrderImportDTO> importList, Long loginUserId) {
        List<PurOrder> orderList = importList.stream().map(dto -> {
            PurOrder order = new PurOrder();
            BeanUtils.copyProperties(dto, order);

            order.setOrderStatus(OrderConstant.ORDER_STATUS_DRAFT);
            order.setPurchaserId(loginUserId);

            Long warehouseId = dto.getWarehouseId();
            BasWarehouse warehouse = basWarehouseMapper.selectById(warehouseId);
            if (warehouse == null) {
                throw new BusinessException("仓库ID【" + warehouseId + "】不存在");
            }

            Double supplierLat = dto.getSupplierLat();
            Double supplierLng = dto.getSupplierLng();
            if (supplierLat == null || supplierLng == null) {
                throw new BusinessException("导入行供应商经纬度不能为空");
            }

            double distanceKm = HaversineUtil.calcDistanceKm(
                    supplierLat,
                    supplierLng,
                    warehouse.getLatitude().doubleValue(),
                    warehouse.getLongitude().doubleValue()
            );

            double transportHour = distanceKm / OrderConstant.TRANSPORT_SPEED_KM_PER_HOUR;
            long transportMinute = Math.round(transportHour * 60);

            LocalDateTime now = LocalDateTime.now();
            LocalDateTime arriveTime = now.plusMinutes(transportMinute);
            order.setEstimatedArrivalTime(arriveTime);
            order.setTimeoutTime(arriveTime.plusMinutes(OrderConstant.ORDER_TIMEOUT_MIN));

            return order;
        }).collect(Collectors.toList());

        saveBatch(orderList);
        return orderList;
    }

    @Override
    public List<BasMaterialSupplierVO> getSupplierMaterial(Long supplierId) {
        return materialSupplierService.listMaterialBySupplierId(supplierId);
    }

    @Override
    public PurchaseCalcVO calcPurchaseTotal(PurchaseCalcDTO dto) {
        PurchaseCalcVO vo = new PurchaseCalcVO();
        List<PurchaseCalcVO.ItemCalcResult> resultList = new ArrayList<>();
        BigDecimal itemTotalAmount = BigDecimal.ZERO;
        BigDecimal freightAmount = dto.getFreightAmount() != null ? dto.getFreightAmount() : BigDecimal.ZERO;

        for (PurOrderItemCalcDTO itemDTO : dto.getItemList()) {
            PurchaseCalcVO.ItemCalcResult result = new PurchaseCalcVO.ItemCalcResult();
            BeanUtils.copyProperties(itemDTO, result);

            BigDecimal unitPrice = itemDTO.getUnitPrice();
            if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                unitPrice = BigDecimal.ZERO;
            }
            result.setUnitPrice(unitPrice);
            BigDecimal itemAmount = itemDTO.getPlanQty().multiply(unitPrice);
            result.setItemAmount(itemAmount);
            itemTotalAmount = itemTotalAmount.add(itemAmount);
            resultList.add(result);
        }

        // 计算总数量（用于按数量分摊运费）
        BigDecimal totalQty = resultList.stream()
                .map(PurchaseCalcVO.ItemCalcResult::getPlanQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 分摊物流成本（按数量均摊，与createOrder保持一致）
        if (freightAmount.compareTo(BigDecimal.ZERO) > 0 && totalQty.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal freightPerUnit = freightAmount.divide(totalQty, 6, RoundingMode.HALF_UP);
            for (PurchaseCalcVO.ItemCalcResult result : resultList) {
                BigDecimal shareFreight = result.getPlanQty().multiply(freightPerUnit);
                result.setShareFreight(shareFreight);
                BigDecimal actualUnitCost = result.getUnitPrice().add(freightPerUnit);
                result.setActualUnitCost(actualUnitCost);
            }
        } else {
            for (PurchaseCalcVO.ItemCalcResult result : resultList) {
                result.setShareFreight(BigDecimal.ZERO);
                result.setActualUnitCost(result.getUnitPrice());
            }
        }

        vo.setItemTotalAmount(itemTotalAmount);
        vo.setFreightAmount(freightAmount);
        vo.setTotalAmount(itemTotalAmount.add(freightAmount));
        vo.setItemList(resultList);
        return vo;
    }
}