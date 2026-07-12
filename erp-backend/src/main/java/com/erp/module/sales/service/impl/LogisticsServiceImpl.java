package com.erp.module.sales.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.utils.BeanCopyUtil;
import com.erp.module.sales.dto.LogisticsReconcileDTO;
import com.erp.module.sales.entity.SalLogistics;
import com.erp.module.sales.mapper.SalLogisticsMapper;
import com.erp.module.sales.service.LogisticsService;
import com.erp.module.sales.vo.LogisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LogisticsServiceImpl extends ServiceImpl<SalLogisticsMapper, SalLogistics> implements LogisticsService {
    @Override
    public List<LogisticsVO> getByOrderId(Long orderId) {
        List<SalLogistics> list = baseMapper.selectList(new LambdaQueryWrapper<SalLogistics>().eq(SalLogistics::getOrderId, orderId));
        return convertToVO(list);
    }

    @Override
    public List<LogisticsVO> getAll() {
        List<SalLogistics> list = baseMapper.selectList(new LambdaQueryWrapper<SalLogistics>().orderByDesc(SalLogistics::getCreateTime));
        return convertToVO(list);
    }

    private List<LogisticsVO> convertToVO(List<SalLogistics> list) {
        return list.stream().map(l -> {
            LogisticsVO vo = BeanCopyUtil.copy(l, LogisticsVO.class);
            if (l.getFreightStatus() == 1) vo.setFreightText("未对账");
            else if (l.getFreightStatus() == 2) vo.setFreightText("已对账");
            else vo.setFreightText("有差异");
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reconcile(LogisticsReconcileDTO dto) {
        SalLogistics log = getById(dto.getLogisticsId());

        // 计算运费差异
        BigDecimal estimated = log.getEstimatedFreight() != null ? log.getEstimatedFreight() : BigDecimal.ZERO;
        BigDecimal actual = log.getFreightAmount() != null ? log.getFreightAmount() : BigDecimal.ZERO;
        BigDecimal difference = actual.subtract(estimated);
        log.setFreightDifference(difference);

        // 差异阈值：10元（可配置）
        BigDecimal threshold = new BigDecimal("10");
        if (difference.abs().compareTo(threshold) > 0) {
            // 差异超过阈值，状态设为3（有差异）
            log.setFreightStatus(3);
        } else {
            // 差异在阈值内，状态设为2（已对账）
            log.setFreightStatus(2);
        }

        log.setReconcileRemark(dto.getReconcileRemark());
        updateById(log);
    }
}