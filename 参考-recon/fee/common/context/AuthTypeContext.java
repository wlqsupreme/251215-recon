package org.bsq.tms.fee.common.context;

/**
 * 认证方式上下文
 * 使用 ThreadLocal 在线程内传递认证方式信息
 * 
 * @author AI Assistant
 * @date 2025-10-24
 */
public class AuthTypeContext {
    
    private static final ThreadLocal<Boolean> USE_API_TOKEN = new ThreadLocal<>();
    private static final ThreadLocal<String> PARAM_NAME = new ThreadLocal<>();
    
    /**
     * 设置使用 API Token 认证
     */
    public static void useApiToken(String paramName) {
        USE_API_TOKEN.set(true);
        PARAM_NAME.set(paramName);
    }
    
    /**
     * 是否使用 API Token 认证
     */
    public static boolean isUseApiToken() {
        return Boolean.TRUE.equals(USE_API_TOKEN.get());
    }
    
    /**
     * 获取参数名
     */
    public static String getParamName() {
        return PARAM_NAME.get();
    }
    
    /**
     * 清理上下文
     */
    public static void clear() {
        USE_API_TOKEN.remove();
        PARAM_NAME.remove();
    }
}

