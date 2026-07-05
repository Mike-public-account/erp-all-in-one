package com.erp.module.purchase.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PurOrderAuditVO {


    private Long id;

    private Long orderId;


    private Long auditorId;


    private String auditorName;


    private Integer auditStatus;


    private String auditRemark;


    private LocalDateTime auditTime;


    private LocalDateTime createTime;
}