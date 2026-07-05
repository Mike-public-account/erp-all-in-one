package com.erp.module.purchase.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.erp.module.purchase.dto.PurPrepayDTO;
import com.erp.module.purchase.dto.PurPrepayQueryDTO;
import com.erp.module.purchase.service.PurPrepayService;
import com.erp.module.purchase.vo.PurPrepayVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class PurPrepayServiceImpl implements PurPrepayService {

    @Override
    public void createPrepay(PurPrepayDTO dto) {
    }

    @Override
    public void writeOffPrepay(Long prepayId, Long orderItemId, BigDecimal writeOffAmount) {
    }

    @Override
    public Page<PurPrepayVO> page(PurPrepayQueryDTO dto) {
        return new Page<>();
    }

    @Override
    public PurPrepayVO getDetail(Long id) {
        return null;
    }
}