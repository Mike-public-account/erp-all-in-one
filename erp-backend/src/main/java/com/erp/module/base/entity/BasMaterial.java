package com.erp.module.base.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("bas_material")
public class BasMaterial extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String materialCode;

    private String materialName;

    private Integer materialType;

    private String spec;

    private String unit;

    private Long categoryId;

    private BigDecimal currentStock;

    private BigDecimal lockedStock;

    private BigDecimal safetyStock;

    private BigDecimal avgCost;

    private BigDecimal lastPurchasePrice;

    private Integer status;
}