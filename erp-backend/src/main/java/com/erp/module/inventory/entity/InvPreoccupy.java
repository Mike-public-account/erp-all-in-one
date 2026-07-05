package com.erp.module.inventory.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("inv_preoccupy")
public class InvPreoccupy extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long materialId;

    private Long warehouseId;

    private Integer preoccupyType;

    private BigDecimal qty;

    private Integer preoccupyStatus;

    private String refType;

    private Long refId;

    private LocalDateTime timeoutTime;
    private LocalDateTime releaseTime;
}