package com.erp.module.sales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.erp.module.report.vo.SalesSummaryVO;
import com.erp.module.sales.entity.SalOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDate;
import java.util.List;


public interface SalOrderMapper extends BaseMapper<SalOrder> {

    /**
     * 统计今日销售单数量
     */
    @Select("SELECT COUNT(*) FROM sal_order WHERE DATE(create_time) = #{today} AND is_deleted = 0")
    Long countTodayOrder(@Param("today") LocalDate today);

    /**
     * 统计今日销售总金额
     */
    @Select("""
        SELECT IFNULL(SUM(soi.amount), 0) 
        FROM sal_order o
        LEFT JOIN sal_order_item soi ON o.id = soi.order_id
        WHERE DATE(o.create_time) = #{today} 
          AND o.is_deleted = 0
          AND o.order_status IN (3, 4)
          AND soi.shipped_qty > 0
    """)
    java.math.BigDecimal sumTodaySalesAmount(@Param("today") LocalDate today);

    /**
     * 统计本月销售毛利
     */
    @Select("""
        SELECT IFNULL(SUM(soi.amount - soi.shipped_qty * IFNULL(soi.unit_cost, 0)), 0) 
        FROM sal_order o
        LEFT JOIN sal_order_item soi ON o.id = soi.order_id
        WHERE DATE_FORMAT(o.create_time, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m') 
          AND o.is_deleted = 0
          AND o.order_status IN (3, 4)
          AND soi.shipped_qty > 0
    """)
    java.math.BigDecimal sumMonthGrossProfit();

    /**
     * 时间段销售汇总，含成本、毛利、毛利率（按客户分组）
     */
    @Select("""
        SELECT c.customer_name AS groupName,
               SUM(soi.shipped_qty) AS saleQty,
               SUM(soi.amount) AS saleAmount,
               SUM(soi.shipped_qty * IFNULL(soi.unit_cost, 0)) AS saleCost,
               SUM(soi.amount - soi.shipped_qty * IFNULL(soi.unit_cost, 0)) AS grossProfit,
               CASE WHEN SUM(soi.amount) > 0 
                    THEN ROUND(SUM(soi.amount - soi.shipped_qty * IFNULL(soi.unit_cost, 0)) / SUM(soi.amount) * 100, 2) 
                    ELSE 0 END AS grossMargin
        FROM sal_order o
        LEFT JOIN sal_order_item soi ON o.id = soi.order_id
        LEFT JOIN bas_customer c ON o.customer_id = c.id
        WHERE DATE(o.create_time) BETWEEN #{start} AND #{end}
          AND o.is_deleted = 0
          AND o.order_status IN (3, 4)
          AND soi.shipped_qty > 0
          AND (#{customerId} IS NULL OR o.customer_id = #{customerId})
          AND (#{materialId} IS NULL OR soi.material_id = #{materialId})
        GROUP BY o.customer_id, c.customer_name
    """)
    List<SalesSummaryVO.Item> sumSalesWithProfit(
            @Param("start") LocalDate startDate,
            @Param("end") LocalDate endDate,
            @Param("customerId") Long customerId,
            @Param("materialId") Long materialId
    );
}