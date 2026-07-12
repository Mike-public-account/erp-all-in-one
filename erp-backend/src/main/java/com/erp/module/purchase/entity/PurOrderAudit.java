package com.erp.module.purchase.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.erp.common.entity.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("pur_order_audit")
public class PurOrderAudit extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    // 采购单ID
    private Long orderId;
    // 审批人ID
    private Long auditorId;
    // 操作人ID（审批时的登录用户）
    @TableField("operator_id")
    private Long operatorId;
    // 审批状态 1通过 2驳回
    private Integer auditStatus;
    // 审批意见
    private String auditRemark;
    private LocalDateTime auditTime;
}