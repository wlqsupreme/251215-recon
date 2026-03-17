package org.bsq.tms.fee.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * API Token 认证方式注解
 * 
 * 在需要使用 API Token 认证的方法上添加此注解
 * 如果不添加此注解，则使用默认的签名认证方式
 * 
 * 使用示例：
 * <pre>
 * {@code
 * @UseApiToken
 * public ResponseDTO calculate(RequestDTO request) {
 *     // 会使用 API Token 认证方式
 *     return restTemplate.postForObject(url, request, ResponseDTO.class);
 * }
 * }
 * </pre>
 * 
 * @author AI Assistant
 * @date 2025-10-24
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface UseApiToken {
    
    /**
     * API Token 在请求体中的参数名
     * 默认为 "apiToken"
     */
    String paramName() default "apiToken";
}

