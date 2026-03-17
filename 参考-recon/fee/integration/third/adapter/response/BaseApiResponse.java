package org.bsq.tms.fee.integration.third.adapter.response;

/**
 * 通用API响应基类
 * 
 * 
 * 
 */
public class BaseApiResponse<T> {
    
    private Integer statusCode;
    private String message;
    private Boolean success;
    private T data;
    
    // Getters and Setters
    public Integer getStatusCode() {
        return statusCode;
    }
    
    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public Boolean getSuccess() {
        return success;
    }
    
    public void setSuccess(Boolean success) {
        this.success = success;
    }
    
    /**
     * 检查响应是否成功（避免空指针异常）
     * 
     * @return 如果成功返回true，否则返回false
     */
    public boolean isSuccess() {
        return success != null && success;
    }
    
    /**
     * 检查响应是否失败（避免空指针异常）
     * 
     * @return 如果失败返回true，否则返回false
     */
    public boolean isFailed() {
        return success == null || !success;
    }
    
    public T getData() {
        return data;
    }
    
    public void setData(T data) {
        this.data = data;
    }
    
    @Override
    public String toString() {
        return "BaseApiResponse{" +
                "statusCode=" + statusCode +
                ", message='" + message + '\'' +
                ", success=" + success +
                ", data=" + data +
                '}';
    }
} 