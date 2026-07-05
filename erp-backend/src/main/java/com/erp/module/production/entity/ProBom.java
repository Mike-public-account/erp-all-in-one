package com.erp.module.production.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("pro_bom")
public class ProBom extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long productId;

    private Long materialId;

    private BigDecimal qtyPerUnit;

    private BigDecimal lossRate;

    private String unit;

    private String remark;
}