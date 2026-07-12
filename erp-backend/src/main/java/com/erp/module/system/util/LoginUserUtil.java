package com.erp.module.system.util;

import com.erp.common.exception.BusinessException;
import com.erp.common.constant.CacheKey;
import com.erp.common.utils.JwtUtil;
import com.erp.module.system.entity.SysRole;
import com.erp.module.system.mapper.SysRoleMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

import static com.erp.common.utils.JwtUtil.getUserId;

@Component
public class LoginUserUtil {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private SysRoleMapper sysRoleMapper;

    /**
     * 从请求头获取当前登录用户ID
     */
    public Long getLoginUserId(HttpServletRequest request) {
        String token = getToken(request);
        Long userId = getUserId(token);
        String userTokenKey = CacheKey.USER_TOKEN + userId;
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(userTokenKey))) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return userId;
    }
    // 无参，直接从上下文拿请求
    public static Long getLoginUserId() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes == null) {
            return null;
        }
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.trim().startsWith("Bearer ")) {
            throw new BusinessException(401, "未携带登录凭证");
        }
        // 提取token并清洗脏字符
        String rawToken = authHeader.trim().replace("Bearer ", "").trim();
        // 清除所有不可见字符（控制字符）和空格
        String cleanToken = rawToken.replaceAll("[\\p{C}\\s]", "");
        if (cleanToken.isBlank()) {
            throw new BusinessException(401, "登录凭证为空");
        }
        return getUserId(cleanToken);
    }

    /**
     * 提取Header中的Token
     */
    private String getToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.trim().startsWith("Bearer ")) {
            throw new BusinessException(401, "未携带登录凭证");
        }
        // 移除Bearer前缀并trim，防止token首尾存在空格
        return header.trim().replace("Bearer ", "").trim();
    }
}