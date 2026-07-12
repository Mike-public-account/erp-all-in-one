package com.erp.module.base.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 物料价格趋势VO
 */


@Data
public class BasMaterialVO {
    private Long id;
    private String materialCode;
    private String materialName;
    private Integer materialType;
    private String spec;
    private String unit;
    private Long categoryId;
    private BigDecimal currentStock;
    private BigDecimal lockedStock;
    private BigDecimal safetyStock;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private List<BasMaterialSupplierVO> supplierList;

    private BigDecimal avgSupplyPrice;
}