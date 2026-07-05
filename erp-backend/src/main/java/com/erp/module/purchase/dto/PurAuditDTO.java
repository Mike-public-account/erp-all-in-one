package com.erp.module.purchase.dto;


import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class PurAuditDTO {

    @NotNull(message = "采购单id不能为空")
    private Long orderId;

    @NotNull(message = "审批人id不能为空")
    private Long auditorId;

    @NotNull(message = "审批状态不能为空 1通过 2驳回")
    private Integer auditStatus;

    private String auditRemark;
}