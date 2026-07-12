package com.erp.module.purchase.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PurOrderItemVO {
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
    private Long supplierId;
    private LocalDateTime actualArrivalTime;
    private String materialCode;
    private String materialName;
    private String unit;
}