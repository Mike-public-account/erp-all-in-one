package com.erp.module.base.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import com.erp.module.base.vo.BasMaterialSupplierVO;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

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

    private Integer status;

    @TableField(exist = false)
    private List<BasMaterialSupplierVO> supplierList;

    @TableField(exist = false)
    private BigDecimal avgSupplyPrice;
}