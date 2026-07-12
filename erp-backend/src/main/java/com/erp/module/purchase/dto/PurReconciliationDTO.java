package com.erp.module.purchase.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PurReconciliationDTO {
    /** 对账主键ID，编辑时传 */
    private Long id;

    /** 供应商ID */
    @NotNull(message = "供应商不能为空")
    private Long supplierId;

    /** 对账周期开始时间 */
    @NotNull(message = "对账开始日期不能为空")
    private LocalDateTime startTime;

    /** 对账周期结束时间 */
    @NotNull(message = "对账结束日期不能为空")
    private LocalDateTime endTime;

    /** 本期入库总金额（自动计算，前端可不传） */
    private BigDecimal totalAmount;

    /** 预付抵扣金额 */
    private BigDecimal prepayDeduct;

    /** 扣款金额 */
    private BigDecimal deductionAmount;

    /** 实际应付金额（自动计算） */
    private BigDecimal actualPayAmount;

    /** 对账备注 */
    private String remark;

    /** 操作人ID（当前登录用户ID） */
    @NotNull(message = "操作人不能为空")
    private Long operatorId;

    /** 本次勾选对账的采购明细ID集合（核心，后端用来批量生成对账明细） */
    @NotNull(message = "请选择需要对账的采购入库明细")
    private List<Long> orderItemIdList;
}