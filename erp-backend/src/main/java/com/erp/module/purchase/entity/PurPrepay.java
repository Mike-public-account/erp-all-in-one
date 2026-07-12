package com.erp.module.purchase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("pur_prepay")
public class PurPrepay extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String prepayNo;
    private Long orderId;
    private Long supplierId;
    private BigDecimal prepayAmount;
    private BigDecimal writeOffAmount;
    private Integer prepayStatus;
    private String remark;
    @TableField("creator_id")
    private Long creatorId;
}