package com.erp.module.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.erp.common.utils.PageConvertUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.module.base.entity.BasMaterial;
import com.erp.module.base.entity.BasSupplier;
import com.erp.module.base.mapper.BasMaterialMapper;
import com.erp.module.base.mapper.BasMaterialSupplierMapper;
import com.erp.module.base.mapper.BasSupplierMapper;
import com.erp.module.base.vo.BasMaterialSupplierVO;
import com.erp.module.finance.dto.SuggestionQueryDTO;
import com.erp.module.finance.entity.FinPurchaseSuggestion;
import com.erp.module.finance.mapper.FinPurchaseSuggestionMapper;
import com.erp.module.finance.service.SuggestionService;
import com.erp.module.finance.vo.PurchaseSuggestionVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SuggestionServiceImpl extends ServiceImpl<FinPurchaseSuggestionMapper, FinPurchaseSuggestion>
        implements SuggestionService {

    private final FinPurchaseSuggestionMapper suggestMapper;
    private final BasMaterialMapper materialMapper;
    private final BasSupplierMapper supplierMapper;
    private final BasMaterialSupplierMapper materialSupplierMapper;

    // 手动构造器注入，完全抛弃lombok，彻底解决注解识别爆红
    public SuggestionServiceImpl(FinPurchaseSuggestionMapper suggestMapper,
                                 BasMaterialMapper materialMapper,
                                 BasSupplierMapper supplierMapper,
                                 BasMaterialSupplierMapper materialSupplierMapper) {
        this.suggestMapper = suggestMapper;
        this.materialMapper = materialMapper;
        this.supplierMapper = supplierMapper;
        this.materialSupplierMapper = materialSupplierMapper;
    }

    @Override
    public Page<PurchaseSuggestionVO> pageSuggest(SuggestionQueryDTO dto) {
        Long pageNum = dto.getPageNum() == null ? 1L : dto.getPageNum();
        Long pageSize = dto.getPageSize() == null ? 10L : dto.getPageSize();
        Page<FinPurchaseSuggestion> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<FinPurchaseSuggestion> wrapper = new LambdaQueryWrapper<>();
        if (dto.getUrgencyLevel() != null) {
            wrapper.eq(FinPurchaseSuggestion::getUrgencyLevel, dto.getUrgencyLevel());
        }
        if (dto.getMaterialId() != null) {
            wrapper.eq(FinPurchaseSuggestion::getMaterialId, dto.getMaterialId());
        }
        Page<FinPurchaseSuggestion> data = baseMapper.selectPage(page, wrapper);

        return PageConvertUtil.convert(data, s -> {
            PurchaseSuggestionVO vo = new PurchaseSuggestionVO();
            vo.setId(s.getId());
            vo.setMaterialId(s.getMaterialId());
            vo.setSupplierId(s.getSupplierId());
            vo.setUrgencyLevel(s.getUrgencyLevel());
            vo.setCurrentStock(s.getCurrentStock());
            vo.setSafetyStock(s.getSafetyStock());
            vo.setAvgWeeklyConsumption(s.getAvgWeeklyConsumption());
            vo.setSuggestedQty(s.getSuggestedQty());
            vo.setRefPrice(s.getRefPrice());
            vo.setCalcTime(s.getCalcTime());

            BasMaterial mat = materialMapper.selectById(s.getMaterialId());
            if (mat != null) {
                vo.setMaterialName(mat.getMaterialName());
                vo.setMaterialCode(mat.getMaterialCode());
            }

            if (s.getUrgencyLevel() == 1) {
                vo.setUrgencyText("紧急采购");
            } else if (s.getUrgencyLevel() == 2) {
                vo.setUrgencyText("建议补货");
            } else {
                vo.setUrgencyText("库存充足");
            }

            BasSupplier sup = supplierMapper.selectById(s.getSupplierId());
            if (sup != null) {
                vo.setSupplierName(sup.getSupplierName());
            }
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refreshAll() {
        // 清空旧采购建议数据
        baseMapper.delete(new LambdaQueryWrapper<>());
        // 查询全部原料物料 type=1
        LambdaQueryWrapper<BasMaterial> matWrapper = new LambdaQueryWrapper<>();
        matWrapper.eq(BasMaterial::getMaterialType, 1);
        List<BasMaterial> rawList = materialMapper.selectList(matWrapper);

        LocalDateTime now = LocalDateTime.now();
        for (BasMaterial mat : rawList) {
            FinPurchaseSuggestion item = new FinPurchaseSuggestion();
            item.setMaterialId(mat.getId());
            item.setCurrentStock(mat.getCurrentStock());
            item.setSafetyStock(mat.getSafetyStock());

            // 近四周平均消耗固定示意值
            BigDecimal avgConsume = new BigDecimal("100");
            item.setAvgWeeklyConsumption(avgConsume);

            // 可用库存 = 当前库存 - 锁定库存
            BigDecimal availableStock = mat.getCurrentStock().subtract(mat.getLockedStock());
            BigDecimal diff = mat.getSafetyStock().subtract(availableStock);
            BigDecimal suggestQty = diff.compareTo(BigDecimal.ZERO) > 0 ? diff : BigDecimal.ZERO;
            item.setSuggestedQty(suggestQty);

            // 紧急等级判断（全部替换为可用库存计算）
            if (availableStock.compareTo(mat.getSafetyStock()) <= 0) {
                item.setUrgencyLevel(1);
            } else if (availableStock.compareTo(mat.getSafetyStock().multiply(new BigDecimal("1.5"))) <= 0) {
                item.setUrgencyLevel(2);
            } else {
                item.setUrgencyLevel(3);
            }

            // 根据物料查询绑定的供应商，优先选择主供应商
            List<BasMaterialSupplierVO> supplierList = materialSupplierMapper.listSupplierByMaterialId(mat.getId());
            if (supplierList != null && !supplierList.isEmpty()) {
                // 优先选择主供应商（is_main=1）
                BasMaterialSupplierVO mainSupplier = supplierList.stream()
                        .filter(s -> s.getIsMain() != null && s.getIsMain() == 1)
                        .findFirst()
                        .orElse(null);
                // 如果没有主供应商，选择第一个
                BasMaterialSupplierVO selected = mainSupplier != null ? mainSupplier : supplierList.get(0);
                item.setSupplierId(selected.getSupplierId());
                // 设置参考价格
                BasSupplier sup = supplierMapper.selectById(selected.getSupplierId());
                if (sup != null) {
                    // 使用供应商的参考价（此处简化处理，实际应从物料供应商关联表取定价）
                    item.setRefPrice(BigDecimal.ZERO);
                }
            } else {
                // 如果没有绑定供应商，设为null
                item.setSupplierId(null);
                item.setRefPrice(BigDecimal.ZERO);
            }
            item.setCalcTime(now);
            save(item);
        }
    }
}