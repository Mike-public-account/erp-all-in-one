package com.erp.module.purchase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.erp.module.purchase.entity.PurPrepay;
import com.erp.module.purchase.vo.PurPrepayVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface PurPrepayMapper extends BaseMapper<PurPrepay> {
    IPage<PurPrepayVO> pageByOrderId(Page<PurPrepayVO> page, @Param("orderId") Long orderId);
    List<PurPrepayVO> listByOrderId(@Param("orderId") Long orderId);
}