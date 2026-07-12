package com.erp.module.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("bas_material_supplier")
public class BasMaterialSupplier {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long materialId;
    private Long supplierId;
    private Integer leadDay;
    private BigDecimal minOrderQty;
    private Integer isMain;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer isDeleted;
}