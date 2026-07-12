package com.erp.module.purchase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pur_reconciliation")
public class PurReconciliation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String reconciliationNo;

    private Long supplierId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal totalAmount;

    private BigDecimal prepayDeduct;

    private BigDecimal deductionAmount;

    private BigDecimal actualPayAmount;

    private Integer reconcileStatus;

    private Long operatorId;

    private LocalDateTime confirmTime;

    private LocalDateTime payTime;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}