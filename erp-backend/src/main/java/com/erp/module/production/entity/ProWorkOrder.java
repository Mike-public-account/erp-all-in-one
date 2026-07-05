package com.erp.module.production.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pro_work_order")
public class ProWorkOrder extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String workOrderNo;

    private Long productId;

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

    private String remark;
}