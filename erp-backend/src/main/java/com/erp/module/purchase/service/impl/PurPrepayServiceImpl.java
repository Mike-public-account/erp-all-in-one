package com.erp.module.purchase.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.erp.common.exception.BusinessException;
import com.erp.module.purchase.dto.PurPrepayDTO;
import com.erp.module.purchase.dto.PurPrepayQueryDTO;
import com.erp.module.purchase.entity.PurOrder;
import com.erp.module.purchase.entity.PurPrepay;
import com.erp.module.purchase.entity.PurPrepayWriteoff;
import com.erp.module.purchase.mapper.PurOrderMapper;
import com.erp.module.purchase.mapper.PurPrepayMapper;
import com.erp.module.purchase.service.PurPrepayService;
import com.erp.module.purchase.vo.PurPrepayVO;
import com.erp.module.system.util.LoginUserUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
public class PurPrepayServiceImpl extends ServiceImpl<PurPrepayMapper, PurPrepay> implements PurPrepayService {

    private final PurOrderMapper orderMapper;
    private final LoginUserUtil loginUserUtil;
    private static final AtomicLong SEQ = new AtomicLong(0);

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createPrepay(PurPrepayDTO dto) {
        PurOrder order = orderMapper.selectById(dto.getOrderId());
        if (order == null) {
            throw new BusinessException("采购单不存在");
        }
        if (!order.getOrderStatus().equals(3)) {
            throw new BusinessException("仅审批通过的采购单可登记预付款");
        }

        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        Long creatorId = loginUserUtil.getLoginUserId(request);

        PurPrepay prepay = new PurPrepay();
        prepay.setPrepayNo(generatePrepayNo());
        prepay.setOrderId(dto.getOrderId());
        prepay.setSupplierId(order.getSupplierId());
        prepay.setPrepayAmount(dto.getPrepayAmount());
        prepay.setWriteOffAmount(BigDecimal.ZERO);
        prepay.setPrepayStatus(1);
        prepay.setRemark(dto.getRemark());
        prepay.setCreatorId(creatorId);

        save(prepay);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void writeOffPrepay(Long prepayId, Long orderItemId, BigDecimal writeOffAmount) {
        PurPrepay prepay = getById(prepayId);
        if (prepay == null) {
            throw new BusinessException("预付款记录不存在");
        }
        if (prepay.getPrepayStatus().equals(3)) {
            throw new BusinessException("预付款已结清，无法继续核销");
        }

        BigDecimal remaining = prepay.getPrepayAmount().subtract(prepay.getWriteOffAmount());
        if (writeOffAmount.compareTo(remaining) > 0) {
            throw new BusinessException("核销金额超过剩余可核销金额");
        }

        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        Long operatorId = loginUserUtil.getLoginUserId(request);

        // 更新预付款核销金额
        prepay.setWriteOffAmount(prepay.getWriteOffAmount().add(writeOffAmount));
        // 更新状态
        if (prepay.getWriteOffAmount().compareTo(prepay.getPrepayAmount()) == 0) {
            prepay.setPrepayStatus(3); // 已结清
        } else {
            prepay.setPrepayStatus(2); // 部分核销
        }
        updateById(prepay);
    }

    @Override
    public Page<PurPrepayVO> page(PurPrepayQueryDTO dto) {
        Page<PurPrepayVO> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        return (Page<PurPrepayVO>) baseMapper.pageByOrderId(page, dto.getOrderId());
    }

    @Override
    public PurPrepayVO getDetail(Long id) {
        PurPrepay prepay = getById(id);
        if (prepay == null) {
            return null;
        }
        // 查询详情（包含关联信息）
        Page<PurPrepayVO> page = new Page<>(1, 1);
        IPage<PurPrepayVO> result = baseMapper.pageByOrderId(page, prepay.getOrderId());
        return result.getRecords().stream()
                .filter(v -> v.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    private String generatePrepayNo() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long seq = SEQ.incrementAndGet() % 10000;
        return "PP" + date + String.format("%04d", seq);
    }
}