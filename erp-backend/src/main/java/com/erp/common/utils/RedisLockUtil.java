package com.erp.common.utils;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class RedisLockUtil {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    private static final long DEFAULT_EXPIRE_TIME = 5;
    private static final TimeUnit DEFAULT_TIME_UNIT = TimeUnit.SECONDS;

    public boolean tryLock(String key) {
        return tryLock(key, DEFAULT_EXPIRE_TIME, DEFAULT_TIME_UNIT);
    }

    public boolean tryLock(String key, long expireTime, TimeUnit timeUnit) {
        String value = UUID.randomUUID().toString();
        Boolean success = redisTemplate.opsForValue().setIfAbsent(key, value, expireTime, timeUnit);
        return Boolean.TRUE.equals(success);
    }

    public void unlock(String key) {
        redisTemplate.delete(key);
    }

    public void lock(String key) throws InterruptedException {
        while (!tryLock(key)) {
            Thread.sleep(50);
        }
    }

    public void lock(String key, long expireTime, TimeUnit timeUnit) throws InterruptedException {
        while (!tryLock(key, expireTime, timeUnit)) {
            Thread.sleep(50);
        }
    }
}