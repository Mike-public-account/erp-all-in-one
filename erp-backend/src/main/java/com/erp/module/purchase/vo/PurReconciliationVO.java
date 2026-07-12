package com.erp.module.purchase.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.erp.module.purchase.entity.PurReconciliationItem;

@Data
public class PurReconciliationVO {
    /** 对账ID */
    private Long id;
    /** 对账单号 */
    private String reconciliationNo;
    /** 供应商ID */
    private Long supplierId;
    /** 供应商名称（页面展示） */
    private String supplierName;
    /** 对账周期开始时间 */
    private LocalDateTime startTime;
    /** 对账周期结束时间 */
    private LocalDateTime endTime;
    /** 本期入库总金额 */
    private BigDecimal totalAmount;
    /** 预付抵扣金额 */
    private BigDecimal prepayDeduct;
    /** 扣款金额 */
    private BigDecimal deductionAmount;
    /** 实际应付金额 */
    private BigDecimal actualPayAmount;
    /** 对账状态 1草稿 2已确认对账 3已付款结清 */
    private Integer reconcileStatus;
    /** 制单人ID */
    private Long operatorId;
    /** 制单人名称 */
    private String operatorName;
    /** 确认对账时间 */
    private LocalDateTime confirmTime;
    /** 付款结清时间 */
    private LocalDateTime payTime;
    /** 对账备注 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 对账明细列表（详情页展示） */
    private List<PurReconciliationItem> itemList;
}