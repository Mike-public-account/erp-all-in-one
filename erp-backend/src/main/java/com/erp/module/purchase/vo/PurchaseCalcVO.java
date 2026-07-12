package com.erp.module.purchase.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class PurchaseCalcVO {
    private BigDecimal itemTotalAmount;

    private BigDecimal freightAmount;

    private BigDecimal totalAmount;

    private List<ItemCalcResult> itemList;

    @Data
    public static class ItemCalcResult {
        private Long materialId;

        private BigDecimal planQty;

        private BigDecimal unitPrice;

        private BigDecimal itemAmount;

        private BigDecimal shareFreight;

        private BigDecimal actualUnitCost;

        private BigDecimal taxRate;
    }
}