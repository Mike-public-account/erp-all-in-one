package com.erp.module.inventory.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.erp.common.constant.CacheKey;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.RedisLockUtil;
import com.erp.common.utils.SecurityUtil;
import com.erp.module.base.mapper.BasMaterialMapper;
import com.erp.module.inventory.dto.InventoryBatchAdjustDTO;
import com.erp.module.inventory.dto.StockOccupyDTO;
import com.erp.module.inventory.entity.InvPreoccupy;
import com.erp.module.inventory.entity.InvStockRecord;
import com.erp.module.inventory.mapper.InvPreoccupyMapper;
import com.erp.module.inventory.mapper.InvStockRecordMapper;
import com.erp.module.inventory.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.erp.module.base.entity.BasMaterial;
import com.erp.module.inventory.dto.StockAdjustDTO;
import com.erp.module.inventory.dto.StockQueryDTO;

@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

    private final InvPreoccupyMapper invPreoccupyMapper;
    private final InvStockRecordMapper stockRecordMapper;
    private final BasMaterialMapper materialMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisLockUtil redisLockUtil;
    private final InvStockRecordMapper invStockRecordMapper;

    private static final String STOCK_LOCK_PREFIX = "erp:stock:lock:";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void preOccupy(StockOccupyDTO dto) {
        String lockKey = STOCK_LOCK_PREFIX + dto.getMaterialId();
        try {
            redisLockUtil.lock(lockKey, 10, TimeUnit.SECONDS);
            
            BasMaterial material = materialMapper.selectById(dto.getMaterialId());
            if (material == null) {
                throw new BusinessException("物料不存在");
            }
            
            BigDecimal availableStock = material.getCurrentStock().subtract(material.getLockedStock() != null ? material.getLockedStock() : BigDecimal.ZERO);
            if (availableStock.compareTo(dto.getQty()) < 0) {
                throw new BusinessException("物料[" + material.getMaterialName() + "]可用库存不足，当前可用: " + availableStock + ", 需要: " + dto.getQty());
            }
            
            InvPreoccupy pre = new InvPreoccupy();
            pre.setMaterialId(dto.getMaterialId());
            pre.setWarehouseId(dto.getWarehouseId());
            pre.setQty(dto.getQty());
            pre.setRefType(dto.getRefType());
            pre.setRefId(dto.getRefId());
            pre.setPreoccupyStatus(1);
            // 自动获取当前登录用户ID作为操作人
            pre.setOperatorId(SecurityUtil.getUserId());
            invPreoccupyMapper.insert(pre);
            
            BigDecimal currentLocked = material.getLockedStock() != null ? material.getLockedStock() : BigDecimal.ZERO;
            material.setLockedStock(currentLocked.add(dto.getQty()));
            materialMapper.updateById(material);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("获取锁失败，请重试");
        } finally {
            redisLockUtil.unlock(lockKey);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseOccupy(InvPreoccupy record) {
        String lockKey = STOCK_LOCK_PREFIX + record.getMaterialId();
        try {
            redisLockUtil.lock(lockKey, 10, TimeUnit.SECONDS);
            
            record.setPreoccupyStatus(2);
            invPreoccupyMapper.updateById(record);
            
            BasMaterial material = materialMapper.selectById(record.getMaterialId());
            if (material != null && material.getLockedStock() != null) {
                BigDecimal newLocked = material.getLockedStock().subtract(record.getQty());
                material.setLockedStock(newLocked.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : newLocked);
                materialMapper.updateById(material);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("获取锁失败，请重试");
        } finally {
            redisLockUtil.unlock(lockKey);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releasePreoccupyByRef(Long refId, String refType) {
        LambdaQueryWrapper<InvPreoccupy> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(InvPreoccupy::getRefId, refId);
        wrapper.eq(InvPreoccupy::getRefType, refType);
        wrapper.eq(InvPreoccupy::getPreoccupyStatus, 1);
        List<InvPreoccupy> list = invPreoccupyMapper.selectList(wrapper);
        for (InvPreoccupy item : list) {
            releaseOccupy(item);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStock(Long materialId, Long warehouseId, BigDecimal qty,
                           BigDecimal unitPrice, String refType, Long refId,
                           Long refItemId, Long operatorId) {
        String lockKey = STOCK_LOCK_PREFIX + materialId;
        try {
            redisLockUtil.lock(lockKey, 10, TimeUnit.SECONDS);

            // 行锁查询物料，防止并发库存错乱
            BasMaterial material = materialMapper.selectByIdForUpdate(materialId);
            if (material == null) {
                throw new BusinessException("物料不存在");
            }

            BigDecimal currentStock = Optional.ofNullable(material.getCurrentStock()).orElse(BigDecimal.ZERO);
            BigDecimal currentLocked = Optional.ofNullable(material.getLockedStock()).orElse(BigDecimal.ZERO);
            Integer materialType = material.getMaterialType();

            if (qty.compareTo(BigDecimal.ZERO) > 0) {
                // ========== 正数：入库操作 ==========
                // 增加实际库存
                BigDecimal newStock = currentStock.add(qty);
                material.setCurrentStock(newStock);

                // 根据业务类型决定是否释放预占
                if ("PUR_ORDER".equals(refType)) {
                    // 采购入库：释放预占库存（预占转为实际库存）
                    BigDecimal newLocked = currentLocked.subtract(qty);
                    material.setLockedStock(newLocked.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : newLocked);
                }
                // PRO_WORK_ORDER 成品入库：不操作预占
                // SALE_ORDER：不会有入库场景

            } else {
                // ========== 负数：出库操作 ==========
                BigDecimal outQty = qty.abs();

                // 根据物料类型校验库存
                BigDecimal availableStock;
                if (materialType == 1 || materialType == 2) {
                    // 原料/半成品：校验可用库存（实际库存 - 预占库存）
                    availableStock = currentStock.subtract(currentLocked);
                    if (availableStock.compareTo(outQty) < 0) {
                        throw new BusinessException("物料[" + material.getMaterialName() + "]可用库存不足，当前可用: " + availableStock + ", 需要: " + outQty);
                    }
                    // 扣减实际库存
                    BigDecimal newStock = currentStock.subtract(outQty);
                    material.setCurrentStock(newStock);
                    // 减少预占库存
                    BigDecimal newLocked = currentLocked.subtract(outQty);
                    material.setLockedStock(newLocked.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : newLocked);
                } else if (materialType == 3) {
                    // 成品：只校验实际库存
                    availableStock = currentStock;
                    if (availableStock.compareTo(outQty) < 0) {
                        throw new BusinessException("物料[" + material.getMaterialName() + "]实际库存不足，当前库存: " + availableStock + ", 需要: " + outQty);
                    }
                    // 扣减实际库存，不操作预占
                    BigDecimal newStock = currentStock.subtract(outQty);
                    material.setCurrentStock(newStock);
                } else {
                    throw new BusinessException("未知物料类型，无法出库");
                }
            }

            materialMapper.updateById(material);

            // 记录库存流水
            InvStockRecord record = new InvStockRecord();
            record.setMaterialId(materialId);
            record.setWarehouseId(warehouseId);
            record.setRecordType(qty.compareTo(BigDecimal.ZERO) >= 0 ? 1 : 2); // 1入库 2出库
            record.setStockStatus(qty.compareTo(BigDecimal.ZERO) >= 0 ? 2 : 4); // 2入库后 4出库后
            record.setQtyChange(qty);
            if (unitPrice != null) {
                record.setUnitCost(unitPrice);
                record.setTotalCost(qty.abs().multiply(unitPrice));
            }
            record.setRefType(refType);
            record.setRefId(refId);
            record.setRefItemId(refItemId);
            record.setOperatorId(operatorId);
            stockRecordMapper.insert(record);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("获取锁失败，请重试");
        } finally {
            redisLockUtil.unlock(lockKey);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purchaseIn(Long materialId, Long warehouseId, BigDecimal inQty,
                           BigDecimal unitPrice, String refType, Long refId,
                           Long refItemId, Long operatorId) {
        // 调用统一方法，正数入库
        updateStock(materialId, warehouseId, inQty, unitPrice, refType, refId, refItemId, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stockOut(Long materialId, Long warehouseId, BigDecimal outQty,
                         String refType, Long refId, Long operatorId) {
        // 调用统一方法，负数出库（传入负数值）
        updateStock(materialId, warehouseId, outQty.multiply(new BigDecimal("-1")), null, refType, refId, null, operatorId);
    }
    @Override
    public IPage<BasMaterial> pageStock(Page<BasMaterial> page, StockQueryDTO dto) {
        LambdaQueryWrapper<BasMaterial> wrapper = new LambdaQueryWrapper<>();
        // 物料名称/编码模糊查询
        if (dto.getKeyword() != null && !dto.getKeyword().isEmpty()) {
            wrapper.and(w -> w.like(BasMaterial::getMaterialCode, dto.getKeyword())
                    .or().like(BasMaterial::getMaterialName, dto.getKeyword()));
        }
        // 物料类型
        if (dto.getMaterialType() != null) {
            wrapper.eq(BasMaterial::getMaterialType, dto.getMaterialType());
        }
        // 分类
        if (dto.getCategoryId() != null) {
            wrapper.eq(BasMaterial::getCategoryId, dto.getCategoryId());
        }
        // 仅预警
        if (Integer.valueOf(1).equals(dto.getWarnFlag())) {
            wrapper.apply("current_stock - locked_stock <= safety_stock");
        }
        wrapper.orderByDesc(BasMaterial::getId);
        return materialMapper.selectPage(page, wrapper);
    }

    @Override
    public List<InvStockRecord> getRecordByMaterialId(Long materialId) {
        LambdaQueryWrapper<InvStockRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(InvStockRecord::getMaterialId, materialId);
        wrapper.orderByDesc(InvStockRecord::getCreateTime);
        return stockRecordMapper.selectList(wrapper);
    }

    @Override
    public List<BasMaterial> getWarningMaterial() {
        LambdaQueryWrapper<BasMaterial> wrapper = new LambdaQueryWrapper<>();
        wrapper.apply("current_stock - locked_stock <= safety_stock");
        return materialMapper.selectList(wrapper);
    }

    @Override
    public List<InvPreoccupy> getAllPreoccupy() {
        LambdaQueryWrapper<InvPreoccupy> wrapper = new LambdaQueryWrapper<>();
        // 移除状态限制，返回所有预占记录（有效/已释放/已转正），由前端筛选
        wrapper.orderByDesc(InvPreoccupy::getCreateTime);
        return invPreoccupyMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjustStock(StockAdjustDTO dto) {
        String lockKey = STOCK_LOCK_PREFIX + dto.getMaterialId();
        try {
            redisLockUtil.lock(lockKey, 10, TimeUnit.SECONDS);
            
            BasMaterial mat = materialMapper.selectById(dto.getMaterialId());
            if (mat == null) {
                throw new BusinessException("物料不存在");
            }
            BigDecimal oldStock = mat.getCurrentStock();
            BigDecimal diff = dto.getNewStock().subtract(oldStock);

            mat.setCurrentStock(dto.getNewStock());
            materialMapper.updateById(mat);

            InvStockRecord record = new InvStockRecord();
            record.setMaterialId(dto.getMaterialId());
            record.setWarehouseId(dto.getWarehouseId());
            record.setRecordType(3);
            record.setStockStatus(diff.compareTo(BigDecimal.ZERO) >= 0 ? 2 : 4);
            record.setQtyChange(diff);
            record.setQtyAfter(dto.getNewStock());
            record.setRefType("STOCK_ADJUST");
            record.setRemark(dto.getAdjustRemark());
            stockRecordMapper.insert(record);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("获取锁失败，请重试");
        } finally {
            redisLockUtil.unlock(lockKey);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchAdjustStock(InventoryBatchAdjustDTO dto) {
        List<InventoryBatchAdjustDTO.AdjustItemDTO> itemList = dto.getItemList();
        for (InventoryBatchAdjustDTO.AdjustItemDTO item : itemList) {
            String lockKey = STOCK_LOCK_PREFIX + item.getMaterialId();
            try {
                redisLockUtil.lock(lockKey, 10, TimeUnit.SECONDS);
                
                BasMaterial mat = materialMapper.selectById(item.getMaterialId());
                if (mat == null) {
                    throw new BusinessException("物料ID[" + item.getMaterialId() + "]不存在");
                }
                BigDecimal newStock = mat.getCurrentStock().add(item.getAdjustQty());
                if (newStock.compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException("物料[" + mat.getMaterialName() + "]调整后库存不可为负数");
                }
                mat.setCurrentStock(newStock);
                materialMapper.updateById(mat);

                InvStockRecord record = new InvStockRecord();
                record.setMaterialId(item.getMaterialId());
                record.setWarehouseId(item.getWarehouseId());
                record.setRecordType(8);
                record.setStockStatus(newStock.compareTo(BigDecimal.ZERO) >= 0 ? 2 : 4);
                record.setQtyChange(item.getAdjustQty());
                record.setQtyAfter(newStock);
                record.setRemark(dto.getAdjustRemark() + " | " + item.getRemark());
                stockRecordMapper.insert(record);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException("获取锁失败，请重试");
            } finally {
                redisLockUtil.unlock(lockKey);
            }
        }
    }

    @Override
    public void syncMaterialStockCache(BasMaterial basMaterial) {
        String cacheKey = CacheKey.MATERIAL_STOCK + basMaterial.getId();
        String json = JSON.toJSONString(basMaterial);
        // 缓存30分钟过期
        redisTemplate.opsForValue().set(cacheKey, json, 30, TimeUnit.MINUTES);
    }

    @Override
    public IPage<InvStockRecord> pageRecord(Page<InvStockRecord> page, StockQueryDTO dto) {
        LambdaQueryWrapper<InvStockRecord> wrapper = new LambdaQueryWrapper<>();
        String keyword = dto.getKeyword();
        if (keyword != null && !keyword.isBlank()) {
            try {
                Long materialId = Long.parseLong(keyword.trim());
                wrapper.eq(InvStockRecord::getMaterialId, materialId);
            } catch (NumberFormatException ignored) {
            }
        }

        wrapper.orderByDesc(InvStockRecord::getCreateTime);
        return invStockRecordMapper.selectPage(page, wrapper);
    }
}