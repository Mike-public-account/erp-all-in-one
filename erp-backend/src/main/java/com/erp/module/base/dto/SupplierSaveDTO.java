package com.erp.module.base.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;

@Data
public class SupplierSaveDTO {
    private Long id;
    @NotBlank(message = "供应商编码不能为空")
    private String supplierCode;
    @NotBlank(message = "供应商名称不能为空")
    private String supplierName;
    private String contactPerson;
    private String contactPhone;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String bankName;
    private String bankAccount;
    private String taxNo;
    private Integer status = 1;
}