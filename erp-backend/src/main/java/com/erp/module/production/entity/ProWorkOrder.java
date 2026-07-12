package com.erp.module.production.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pro_work_order")
public class ProWorkOrder {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String workOrderNo;
    /** 成品ID */
    private Long productId;
    /** 来源销售单ID（数据库不存在，仅用于查询展示） */
    @TableField(exist = false)
    private Long saleOrderId;

    /** 来源销售单号（数据库不存在，仅用于查询展示） */
    @TableField(exist = false)
    private String saleOrderNo;

    private BigDecimal planQty;

    private BigDecimal actualQty;

    private Integer orderStatus;

    private LocalDateTime planStartTime;

    private LocalDateTime planEndTime;

    private LocalDateTime actualEndTime;

    private Long warehouseId;

    private Long creatorId;

    private BigDecimal totalMaterialCost;

    private BigDecimal unitMaterialCost;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    private String remark;
}