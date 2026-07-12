package com.erp.module.purchase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("pur_order_item")
public class PurOrderItem {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long materialId;

    private BigDecimal planQty;

    private BigDecimal arrivedQty;

    private BigDecimal unitPrice;

    private BigDecimal amount;

    private BigDecimal taxRate;

    private BigDecimal shareFreight;

    private BigDecimal actualUnitCost;

    private String remark;
}