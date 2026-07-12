package com.erp.module.finance.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.utils.BeanCopyUtil;
import com.erp.common.utils.PageConvertUtil;
import com.erp.module.base.entity.BasMaterial;
import com.erp.module.base.mapper.BasMaterialMapper;
import com.erp.module.finance.dto.CostQueryDTO;
import com.erp.module.finance.entity.FinCostRecord;
import com.erp.module.finance.mapper.FinCostRecordMapper;
import com.erp.module.finance.service.CostCalcService;
import com.erp.module.finance.vo.CostRecordVO;
import com.erp.module.purchase.entity.PurOrderItem;
import com.erp.module.purchase.mapper.PurOrderItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class CostCalcServiceImpl extends ServiceImpl<FinCostRecordMapper, FinCostRecord> implements CostCalcService {
    private final FinCostRecordMapper costRecordMapper;
    private final BasMaterialMapper materialMapper;
    private final PurOrderItemMapper purOrderItemMapper;

    @Override
    public BigDecimal getRealtimeCost(Long productId) {
        // 1. 校验物料是否存在
        BasMaterial mat = materialMapper.selectById(productId);
        if (mat == null) {
            return BigDecimal.ZERO;
        }

        // 2. 根据物料类型选择不同的成本计算方式
        if (mat.getMaterialType() == 1) {
            // 原料：查询采购记录计算加权平均成本
            return calcRawMaterialCost(productId);
        } else if (mat.getMaterialType() == 3) {
            // 成品：查询成本核算记录获取最新单位成本
            return calcFinishedProductCost(productId);
        } else {
            // 半成品：暂时按原料逻辑处理
            return calcRawMaterialCost(productId);
        }
    }

    /**
     * 计算原料成本（从采购记录获取）
     */
    private BigDecimal calcRawMaterialCost(Long materialId) {
        List<PurOrderItem> itemList = purOrderItemMapper.listItemByMaterialId(materialId);
        if (CollectionUtils.isEmpty(itemList)) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalNum = BigDecimal.ZERO;

        for (PurOrderItem item : itemList) {
            BigDecimal price = item.getUnitPrice() == null ? BigDecimal.ZERO : item.getUnitPrice();
            BigDecimal num = item.getPlanQty() == null ? BigDecimal.ZERO : item.getPlanQty();
            BigDecimal logistics = item.getShareFreight() == null ? BigDecimal.ZERO : item.getShareFreight();

            BigDecimal singleTotal = price.multiply(num).add(logistics);
            totalAmount = totalAmount.add(singleTotal);
            totalNum = totalNum.add(num);
        }

        if (totalNum.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return totalAmount.divide(totalNum, 4, BigDecimal.ROUND_HALF_UP);
    }

    /**
     * 计算成品成本（从成本核算记录获取）
     */
    private BigDecimal calcFinishedProductCost(Long materialId) {
        // 查询最新的成本核算记录
        LambdaQueryWrapper<FinCostRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FinCostRecord::getMaterialId, materialId);
        wrapper.orderByDesc(FinCostRecord::getCalcTime);
        wrapper.last("LIMIT 1");

        FinCostRecord record = baseMapper.selectOne(wrapper);
        if (record != null && record.getUnitCost() != null) {
            return record.getUnitCost();
        }

        // 如果没有核算记录，尝试从物料档案获取参考成本
        BasMaterial mat = materialMapper.selectById(materialId);
        if (mat != null && mat.getAvgCost() != null) {
            return mat.getAvgCost();
        }

        return BigDecimal.ZERO;
    }

    @Override
    public Page<CostRecordVO> pageCost(CostQueryDTO dto) {
        Long pageNum = dto.getPageNum() == null ? 1L : dto.getPageNum();
        Long pageSize = dto.getPageSize() == null ? 10L : dto.getPageSize();
        Page<FinCostRecord> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<FinCostRecord> wrapper = new LambdaQueryWrapper<>();
        if (dto.getMaterialId() != null) {
            wrapper.eq(FinCostRecord::getMaterialId, dto.getMaterialId());
        }
        if (dto.getSettlePeriod() != null) {
            wrapper.eq(FinCostRecord::getSettlePeriod, dto.getSettlePeriod());
        }
        if (dto.getStartDate() != null) {
            wrapper.ge(FinCostRecord::getCalcTime, dto.getStartDate());
        }
        if (dto.getEndDate() != null) {
            wrapper.le(FinCostRecord::getCalcTime, dto.getEndDate());
        }
        wrapper.orderByDesc(FinCostRecord::getCalcTime);
        Page<FinCostRecord> data = baseMapper.selectPage(page, wrapper);

        return PageConvertUtil.convert(data, r -> {
            CostRecordVO vo = BeanCopyUtil.copy(r, CostRecordVO.class);
            BasMaterial m = materialMapper.selectById(r.getMaterialId());
            if (m != null) {
                vo.setMaterialName(m.getMaterialName());
            }
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualCalc(String period) {
        // 参数校验
        if (period == null || period.isBlank()) {
            throw new IllegalArgumentException("核算周期不能为空");
        }
        // 解析月份格式 YYYY-MM
        String[] parts = period.split("-");
        if (parts.length != 2) {
            throw new IllegalArgumentException("周期格式应为 YYYY-MM");
        }
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]);
        LocalDate firstDayOfMonth = LocalDate.of(year, month, 1);
        LocalDate lastDayOfMonth = firstDayOfMonth.plusMonths(1).minusDays(1);
        
        // 使用按月核算
        monthlyCalc(firstDayOfMonth, lastDayOfMonth, period);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void monthlyCalc(LocalDate firstDay, LocalDate lastDay, String period) {
        // 先删除旧数据，避免重复核算
        LambdaQueryWrapper<FinCostRecord> delWrapper = new LambdaQueryWrapper<>();
        delWrapper.eq(FinCostRecord::getSettlePeriod, period);
        remove(delWrapper);

        List<FinCostRecord> workSumList = costRecordMapper.sumWorkOrderByRange(firstDay, lastDay);
        final int scale6 = 6;
        final int scale4 = 4;
        final BigDecimal hundred = new BigDecimal("100");

        for (FinCostRecord s : workSumList) {
            BigDecimal totalInput = s.getTotalInputQty() == null ? BigDecimal.ZERO : s.getTotalInputQty();
            BigDecimal totalCost = s.getTotalMaterialCost() == null ? BigDecimal.ZERO : s.getTotalMaterialCost();
            if (totalInput.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal unitCost = totalCost.divide(totalInput, scale6, RoundingMode.HALF_UP);

            BigDecimal saleQty = costRecordMapper.sumSaleQty(s.getMaterialId(), firstDay, lastDay);
            saleQty = saleQty == null ? BigDecimal.ZERO : saleQty;
            BigDecimal saleAmount = costRecordMapper.sumSaleAmount(s.getMaterialId(), firstDay, lastDay);
            saleAmount = saleAmount == null ? BigDecimal.ZERO : saleAmount;

            BigDecimal saleCost = saleQty.multiply(unitCost);
            BigDecimal grossProfit = saleAmount.subtract(saleCost);
            BigDecimal grossMargin = BigDecimal.ZERO;

            if (saleAmount.compareTo(BigDecimal.ZERO) > 0) {
                grossMargin = grossProfit.divide(saleAmount, scale4, RoundingMode.HALF_UP).multiply(hundred);
            }

            s.setSettleType(2);
            s.setSettlePeriod(period);
            s.setUnitCost(unitCost);
            s.setSaleQty(saleQty);
            s.setSaleAmount(saleAmount);
            s.setGrossProfit(grossProfit);
            s.setGrossMargin(grossMargin);
            s.setCalcTime(LocalDateTime.now());
            save(s);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void weeklyCalc(LocalDate monday, LocalDate sunday, String period) {
        // 修复：同一周期先删除旧数据，避免重复核算重复入库
        LambdaQueryWrapper<FinCostRecord> delWrapper = new LambdaQueryWrapper<>();
        delWrapper.eq(FinCostRecord::getSettlePeriod, period);
        remove(delWrapper);

        List<FinCostRecord> workSumList = costRecordMapper.sumWorkOrderByRange(monday, sunday);
        final int scale6 = 6;
        final int scale4 = 4;
        final BigDecimal hundred = new BigDecimal("100");

        for (FinCostRecord s : workSumList) {
            BigDecimal totalInput = s.getTotalInputQty() == null ? BigDecimal.ZERO : s.getTotalInputQty();
            BigDecimal totalCost = s.getTotalMaterialCost() == null ? BigDecimal.ZERO : s.getTotalMaterialCost();
            if (totalInput.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal unitCost = totalCost.divide(totalInput, scale6, RoundingMode.HALF_UP);

            BigDecimal saleQty = costRecordMapper.sumSaleQty(s.getMaterialId(), monday, sunday);
            saleQty = saleQty == null ? BigDecimal.ZERO : saleQty;
            BigDecimal saleAmount = costRecordMapper.sumSaleAmount(s.getMaterialId(), monday, sunday);
            saleAmount = saleAmount == null ? BigDecimal.ZERO : saleAmount;

            BigDecimal saleCost = saleQty.multiply(unitCost);
            BigDecimal grossProfit = saleAmount.subtract(saleCost);
            BigDecimal grossMargin = BigDecimal.ZERO;

            if (saleAmount.compareTo(BigDecimal.ZERO) > 0) {
                grossMargin = grossProfit.divide(saleAmount, scale4, RoundingMode.HALF_UP).multiply(hundred);
            }

            s.setSettleType(2);
            s.setSettlePeriod(period);
            s.setUnitCost(unitCost);
            s.setSaleQty(saleQty);
            s.setSaleAmount(saleAmount);
            s.setGrossProfit(grossProfit);
            s.setGrossMargin(grossMargin);
            save(s);
        }
    }
}