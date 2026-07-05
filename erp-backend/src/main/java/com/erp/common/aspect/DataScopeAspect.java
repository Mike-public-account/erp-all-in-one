package com.erp.common.aspect;

import com.erp.common.annotation.DataScope;
import com.erp.common.utils.DataScopeContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpServletRequest;

@Slf4j
@Aspect
@Component
public class DataScopeAspect {

    @Pointcut("@annotation(com.erp.common.annotation.DataScope)")
    public void dataScopePointCut() {}

    @Around("dataScopePointCut() && @annotation(dataScope)")
    public Object doAround(ProceedingJoinPoint point, DataScope dataScope) throws Throwable {
        RequestAttributes attr = RequestContextHolder.getRequestAttributes();
        ServletRequestAttributes servletAttr = (ServletRequestAttributes) attr;
        HttpServletRequest request = servletAttr.getRequest();

        try {
            Long loginUserId = (Long) request.getAttribute("loginUserId");
            boolean isSuperAdmin = loginUserId != null && loginUserId == 1L;
            DataScopeContext.setUserId(loginUserId);
            DataScopeContext.setAdmin(isSuperAdmin);
            return point.proceed();
        } finally {
            DataScopeContext.clear();
        }
    }
}