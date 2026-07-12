package com.erp.common.interceptor;

import com.erp.common.constant.CacheKey;
import com.erp.common.constant.GlobalConstant;
import com.erp.common.exception.BusinessException;
import com.erp.common.utils.JwtUtil;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String authHeader = request.getHeader("Authorization");
        System.out.println("[AuthInterceptor] Authorization header: " + (authHeader != null ? authHeader.length() + " chars" : "null"));
        
        if (authHeader == null || !authHeader.trim().startsWith("Bearer ")) {
            throw new BusinessException(GlobalConstant.UNAUTHORIZED, "未登录，请先登录");
        }
        
        // 提取token并清洗所有脏字符
        String rawToken = authHeader.trim().replace("Bearer ", "").trim();
        // 清除所有不可见字符（控制字符）和空格
        String cleanToken = rawToken.replaceAll("[\\p{C}\\s]", "");
        System.out.println("[AuthInterceptor] rawToken: " + rawToken + " (length: " + rawToken.length() + ")");
        System.out.println("[AuthInterceptor] cleanToken: " + cleanToken + " (length: " + cleanToken.length() + ")");
        
        if (cleanToken.isBlank()) {
            throw new BusinessException(GlobalConstant.UNAUTHORIZED, "登录凭证为空");
        }
        
        Long userId;
        try {
            userId = JwtUtil.getUserId(cleanToken);
            System.out.println("[AuthInterceptor] JWT解析成功, userId: " + userId);
        } catch (Exception e) {
            System.out.println("[AuthInterceptor] JWT解析失败: " + e.getMessage());
            throw new BusinessException(GlobalConstant.UNAUTHORIZED, "Token无效");
        }
        
        String redisKey = CacheKey.USER_TOKEN + userId;
        System.out.println("[AuthInterceptor] Redis key: " + redisKey);
        boolean hasKey = redisTemplate.hasKey(redisKey);
        System.out.println("[AuthInterceptor] Redis hasKey: " + hasKey);
        
        if (!hasKey) {
            throw new BusinessException(GlobalConstant.UNAUTHORIZED, "Token已过期，请重新登录");
        }
        
        request.setAttribute("loginUserId", userId);
        return true;
    }
}