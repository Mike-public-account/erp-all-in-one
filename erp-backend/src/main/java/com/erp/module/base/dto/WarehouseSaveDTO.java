package com.erp.module.base.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;

@Data
public class WarehouseSaveDTO {
    private Long id;
    @NotBlank(message = "仓库编码不能为空")
    private String warehouseCode;
    @NotBlank(message = "仓库名称不能为空")
    private String warehouseName;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Long managerId;
    private Integer status = 1;
}