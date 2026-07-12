package com.erp.module.purchase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.erp.module.purchase.dto.PurReconciliationQueryDTO;
import com.erp.module.purchase.entity.PurOrderItem;
import com.erp.module.purchase.vo.PurOrderItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;


public interface PurOrderItemMapper extends BaseMapper<PurOrderItem> {
    List<PurOrderItemVO> selectAvailableReconcileItem(PurReconciliationQueryDTO dto);

    @Select("SELECT unit_price, plan_qty, share_freight FROM pur_order_item " +
            "WHERE material_id = #{materialId}")
    List<PurOrderItem> listItemByMaterialId(@Param("materialId") Long materialId);
}