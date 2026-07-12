package com.erp.module.base.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MaterialPriceTrendVO {
    /** 采购日期 */
    private String date;
    /** 供应商名称 */
    private String supplierName;
    /** 供应商地址 */
    private String supplierAddress;
    /** 平均单价（含物流分摊） */
    private BigDecimal avgUnitPrice;
    /** 采购数量 */
    private BigDecimal totalQty;
}