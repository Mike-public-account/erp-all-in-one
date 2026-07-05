package com.erp.module.purchase.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.erp.module.purchase.dto.PurReconciliationDTO;
import com.erp.module.purchase.dto.PurReconciliationQueryDTO;
import com.erp.module.purchase.service.PurReconciliationService;
import com.erp.module.purchase.vo.PurReconciliationVO;
import org.springframework.stereotype.Service;

@Service
public class PurReconciliationServiceImpl implements PurReconciliationService {

    @Override
    public void createReconciliation(PurReconciliationDTO dto) {
    }

    @Override
    public Page<PurReconciliationVO> pageList(PurReconciliationQueryDTO dto) {
        return new Page<>();
    }

    @Override
    public void confirmReconciliation(Long reconcileId) {
    }

    @Override
    public PurReconciliationVO getDetail(Long id) {
        return null;
    }
}