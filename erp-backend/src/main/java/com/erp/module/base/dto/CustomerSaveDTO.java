package com.erp.module.base.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;

@Data
public class CustomerSaveDTO {

    private Long id;
    @NotBlank(message = "客户编码不能为空")
    private String customerCode;
    @NotBlank(message = "客户名称不能为空")
    private String customerName;
    private String contactPerson;
    private String contactPhone;
    private String shippingAddress;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private BigDecimal creditLimit;
    private Integer status = 1;
}