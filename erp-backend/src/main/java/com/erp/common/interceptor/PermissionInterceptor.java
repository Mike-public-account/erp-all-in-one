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
        
        // 精确匹配
        if (userPermSet.contains(needPerm)) {
            return true;
        }
        
        // 模糊匹配：如果用户有某模块的操作权限（如 sales:order:add），
        // 则自动认为他有该模块的菜单权限（sales:order:list）
        String[] needParts = needPerm.split(":");
        if (needParts.length >= 3 && "list".equals(needParts[2])) {
            String modulePrefix = needParts[0] + ":" + needParts[1];
            boolean hasModulePermission = userPermSet.stream()
                    .anyMatch(perm -> perm.startsWith(modulePrefix + ":"));
            if (hasModulePermission) {
                return true;
            }
        }
        
        throw new BusinessException(GlobalConstant.FORBIDDEN, "当前账号无操作权限");
    }

    private boolean isSuperAdmin(Long userId) {
        return userId != null && userId == 1L;
    }
}