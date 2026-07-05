package com.erp.module.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
@Data
public class PurchaseSuggestionVO {
    // 所有成员字段统一放在类最上方
    private Long id;
    private Long materialId;
    private String materialName;
    private String materialCode;
    private BigDecimal currentStock;
    private BigDecimal safetyStock;
    private BigDecimal avgWeeklyConsumption;
    private BigDecimal suggestedQty;
    private Integer urgencyLevel;
    private String urgencyText;
    private Long supplierId;
    private String supplierName;
    private BigDecimal refPrice;
    private LocalDateTime calcTime;

}