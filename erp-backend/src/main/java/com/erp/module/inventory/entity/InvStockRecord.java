package com.erp.module.inventory.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存流水表 - 流水记录不应删除，使用 @TableLogic(value="0", delval="0") 禁用逻辑删除
 */
@Data
@TableName("inv_stock_record")
public class InvStockRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long materialId;

    private Long warehouseId;

    private Integer recordType;

    private Integer stockStatus;

    private BigDecimal qtyChange;

    private BigDecimal unitCost;

    private BigDecimal totalCost;

    private BigDecimal qtyAfter;

    private BigDecimal avgCostAfter;

    private String refType;

    private Long refId;

    private Long refItemId;

    private Long operatorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    private String remark;

    /**
     * 禁用逻辑删除 - 库存流水需永久保留
     */
    @TableLogic(value = "0", delval = "0")
    @TableField("is_deleted")
    private Integer isDeleted;
}