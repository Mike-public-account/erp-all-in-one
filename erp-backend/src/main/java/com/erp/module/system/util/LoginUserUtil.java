package com.erp.module.system.util;

import com.erp.common.exception.BusinessException;
import com.erp.common.constant.CacheKey;
import com.erp.common.utils.JwtUtil;
import com.erp.module.system.entity.SysRole;
import com.erp.module.system.mapper.SysRoleMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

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
        Long userId = JwtUtil.getUserId(token);
        String userTokenKey = CacheKey.USER_TOKEN + userId;
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(userTokenKey))) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return userId;
    }

    /**
     * 判断当前登录人是否超级管理员
     * 通过查询用户角色，判断是否包含超级管理员角色(roleCode='super_admin')
     */
    public boolean isSuperAdmin(HttpServletRequest request) {
        Long userId = getLoginUserId(request);
        List<SysRole> roles = sysRoleMapper.selectRoleByUserId(userId);
        if (roles != null && !roles.isEmpty()) {
            return roles.stream().anyMatch(role -> "super_admin".equals(role.getRoleCode()));
        }
        return false;
    }

    /**
     * 提取Header中的Token
     */
    private String getToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BusinessException(401, "未携带登录凭证");
        }
        return header.replace("Bearer ", "");
    }
}