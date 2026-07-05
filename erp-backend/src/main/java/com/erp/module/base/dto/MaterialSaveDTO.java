package com.erp.module.base.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class MaterialSaveDTO {

    private Long id;
    @NotBlank(message = "物料编码不能为空")
    private String materialCode;

    @NotBlank(message = "物料名称不能为空")
    private String materialName;

    @NotNull(message = "物料类型不能为空")
    private Integer materialType;

    @NotBlank(message = "计量单位不能为空")
    private String unit;

    private String spec;

    private BigDecimal lastPurchasePrice;

    private BigDecimal safetyStock;

    private Integer status = 1;

}