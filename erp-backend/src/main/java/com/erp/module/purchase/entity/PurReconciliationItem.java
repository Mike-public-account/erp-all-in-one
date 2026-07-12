package com.erp.module.purchase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("pur_reconciliation_item")
public class PurReconciliationItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reconciliationId;

    private Long orderId;

    private Long orderItemId;

    private Long materialId;

    private BigDecimal arrivedQty;

    private BigDecimal unitPrice;

    private BigDecimal amount;

    private BigDecimal taxRate;

    private String remark;
}