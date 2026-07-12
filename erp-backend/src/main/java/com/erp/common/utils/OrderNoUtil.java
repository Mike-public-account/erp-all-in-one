package com.erp.common.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.concurrent.TimeUnit;

/**
 * 采购PO、销售SO、生产WO、采购对账REC单号工具
 * 使用Redis存储序号，避免服务重启后重复
 */
@Slf4j
@Component
public class OrderNoUtil {

    private static StringRedisTemplate redisTemplate;

    public OrderNoUtil(StringRedisTemplate redisTemplate) {
        OrderNoUtil.redisTemplate = redisTemplate;
    }

    /**
     * 生成单据号（通用方法）
     * @param prefix 前缀 PO/SO/WO/REC
     * @return 单据号 例：WO202606230001
     */
    public static String generate(String prefix) {
        String today = DateUtil.format(DateUtil.date(), DatePattern.PURE_DATE_PATTERN);
        String key = "erp:order:seq:" + prefix + ":" + today;
        
        // 使用Redis原子递增获取序号
        Long seq = redisTemplate.opsForValue().increment(key);
        if (seq == null) {
            // Redis不可用时降级到内存生成（可能重复）
            seq = System.currentTimeMillis() % 10000 + 1;
            log.warn("Redis不可用，降级生成单据号");
        }
        
        // 设置过期时间为第二天凌晨
        redisTemplate.expireAt(key, DateUtil.endOfDay(DateUtil.date()).toJdkDate());
        
        return prefix + today + String.format("%04d", seq);
    }

    // ========== 业务快捷方法 ==========
    /** 生成采购单号 PO+日期+序号 */
    public static String generatePurchaseNo() {
        return generate("PO");
    }

    /** 生成销售单号 SO+日期+序号 */
    public static String generateSaleNo() {
        return generate("SO");
    }

    /** 生成工单号 WO+日期+序号 */
    public static String generateWorkOrderNo() {
        return generate("WO");
    }

    /**
     * 生成采购对账单号 REC+日期+4位序号
     * 示例：REC202607060001
     */
    public static String generateReconciliationNo() {
        return generate("REC");
    }
}