package com.erp.module.sales.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.erp.common.entity.BaseEntity;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("sal_order")
public class SalOrder extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long customerId;

    private Long warehouseId;

    private Integer orderStatus;

    private Integer paymentStatus;

    private BigDecimal totalAmount;

    private BigDecimal discountAmount;

    private BigDecimal actualAmount;

    private Long salesmanId;

    private String remark;
}