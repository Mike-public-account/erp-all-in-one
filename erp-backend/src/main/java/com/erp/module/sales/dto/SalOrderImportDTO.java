package com.erp.module.sales.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class SalOrderImportDTO {
    /** 客户ID */
    @NotNull(message = "客户ID不能为空")
    private Long customerId;

    /** 发货仓库ID */
    @NotNull(message = "仓库ID不能为空")
    private Long warehouseId;

    /** 成品物料ID */
    @NotNull(message = "成品物料ID不能为空")
    private Long materialId;

    /** 销售数量 */
    @NotNull(message = "销售数量不能为空")
    private BigDecimal planQty;

    /** 销售单价 */
    @NotNull(message = "销售单价不能为空")
    private BigDecimal unitPrice;

    /** 客户纬度 */
    private Double customerLat;

    /** 客户经度 */
    private Double customerLng;

    /** 备注 */
    private String remark;
}