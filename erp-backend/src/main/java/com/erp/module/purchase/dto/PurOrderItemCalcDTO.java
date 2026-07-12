package com.erp.module.purchase.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class PurOrderItemCalcDTO {
    @NotNull(message = "物料ID不能为空")
    private Long materialId;

    @NotNull(message = "采购数量不能为空")
    private BigDecimal planQty;

    private BigDecimal unitPrice;

    private BigDecimal taxRate;
}