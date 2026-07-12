package com.erp.module.base.dto;

import lombok.Data;
import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.util.List;

@Data
public class SupplierBindDTO {
    @NotEmpty(message = "供应商列表不能为空")
    @Valid
    private List<BasMaterialSupplierDTO> list;
}