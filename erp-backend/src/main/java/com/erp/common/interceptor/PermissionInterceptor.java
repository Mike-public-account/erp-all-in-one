package com.erp.common.interceptor;

import com.erp.common.annotation.RequirePermission;
import com.erp.common.constant.GlobalConstant;
import com.erp.common.exception.BusinessException;
import com.erp.module.system.service.UserService;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Set;

@Component
public class PermissionInterceptor implements HandlerInterceptor {
    @Resource
    private UserService userService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RequirePermission annotation = handlerMethod.getMethodAnnotation(RequirePermission.class);
        if (annotation == null) {
            return true;
        }
        Long userId = (Long) request.getAttribute("loginUserId");
        if (isSuperAdmin(userId)) {
            return true;
        }
        String needPerm = annotation.value();
        Set<String> userPermSet = userService.getUserPermSet(userId);
        if (!userPermSet.contains(needPerm)) {
            throw new BusinessException(GlobalConstant.FORBIDDEN, "当前账号无操作权限");
        }
        return true;
    }

    private boolean isSuperAdmin(Long userId) {
        return userId != null && userId == 1L;
    }
}