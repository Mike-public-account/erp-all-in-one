package com.erp.module.purchase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.erp.module.purchase.entity.PurReconciliationItem;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;


public interface PurReconciliationItemMapper extends BaseMapper<PurReconciliationItem> {
    // 批量插入对账明细
    int insertBatch(List<PurReconciliationItem> list);
}