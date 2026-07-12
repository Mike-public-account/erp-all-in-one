package com.erp.module.production.vo;

import lombok.Data;

/**
 * 成品BOM状态VO - 用于BOM管理主页面展示
 */
@Data
public class ProductBomVO {
    /** 成品物料ID */
    private Long productId;
    /** 成品物料编码 */
    private String productCode;
    /** 成品物料名称 */
    private String productName;
    /** 是否已配置BOM */
    private Boolean hasBom;
    /** BOM原料数量 */
    private long bomCount;
}