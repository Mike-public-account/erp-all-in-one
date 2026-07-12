package com.erp.module.base.vo;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class BasMaterialSupplierVO {
    private Long id;
    private Long supplierId;
    private String supplierName;
    private String supplierCode;
    private Long materialId;
    private String materialName;
    private String materialCode;
    private Integer leadDay;
    private BigDecimal minOrderQty;
    private Integer isMain;
    private String remark;
}