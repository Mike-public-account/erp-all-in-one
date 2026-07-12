package com.erp.module.purchase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pur_prepay_writeoff")
public class PurPrepayWriteoff {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long prepayId;
    private Long orderId;
    private Long orderItemId;
    private BigDecimal writeOffAmount;
    private LocalDateTime writeOffTime;
    @TableField("operator_id")
    private Long operatorId;
    private String remark;
}