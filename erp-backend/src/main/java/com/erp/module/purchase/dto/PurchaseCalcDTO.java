package com.erp.module.purchase.dto;

import lombok.Data;
import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.math.BigDecimal;
import java.util.List;

@Data
public class PurchaseCalcDTO {
    private Long supplierId;

    @NotEmpty(message = "采购明细不能为空")
    @Valid
    private List<PurOrderItemCalcDTO> itemList;

    private BigDecimal freightAmount;
}