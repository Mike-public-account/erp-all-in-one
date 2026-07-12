package com.erp.module.base.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class BasMaterialSupplierDTO {
    private Long id;

    /** 供应商ID */
    private Long supplierId;

    /** 物料ID */
    private Long materialId;

    private Integer leadDay;

    private BigDecimal minOrderQty;

    private Integer isMain;

    private String remark;
}