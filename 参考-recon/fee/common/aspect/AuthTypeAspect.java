package org.bsq.tms.fee.common.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.bsq.tms.fee.common.annotation.UseApiToken;
import org.bsq.tms.fee.common.context.AuthTypeContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * 认证方式切面
 * 拦截带有 @UseApiToken 注解的方法，设置认证方式上下文
 * 
 * @author AI Assistant
 * @date 2025-10-24
 */
@Slf4j
@Aspect
@Component
public class AuthTypeAspect {
    
    @Around("@annotation(org.bsq.tms.fee.common.annotation.UseApiToken)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        UseApiToken annotation = method.getAnnotation(UseApiToken.class);
        
        try {
            // 设置使用 API Token 认证
            AuthTypeContext.useApiToken(annotation.paramName());
            log.debug("方法 {} 使用 API Token 认证方式", method.getName());
            
            // 执行目标方法
            return joinPoint.proceed();
            
        } finally {
            // 清理上下文
            AuthTypeContext.clear();
        }
    }
}

