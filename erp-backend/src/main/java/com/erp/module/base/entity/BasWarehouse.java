package com.erp.module.base.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("bas_warehouse")
public class BasWarehouse extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String warehouseCode;

    private String warehouseName;

    private BigDecimal longitude;

    private BigDecimal latitude;

    private String address;

    private Long managerId;

    private Integer status;
}