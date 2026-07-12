package com.erp.module.report.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class CostTrendVO {
    private List<Item> trendList;

    @Data
    public static class Item {
        private String period; // 周期 2026-W24
        private BigDecimal unitCost;
        private BigDecimal totalCost;
        // 销售数量
        private BigDecimal saleQty;
        // 销售金额
        private BigDecimal saleAmount;
        // 毛利
        private BigDecimal grossProfit;
        // 毛利率
        private BigDecimal grossMargin;
    }
}