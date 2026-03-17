package org.bsq.tms.fee.common.exception;

/**
 * 物流接口调用异常
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
public class LogisticsApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * 错误码
     */
    private Integer errorCode;

    /**
     * 错误消息
     */
    private String errorMessage;

    /**
     * 接口URL
     */
    private String apiUrl;

    /**
     * 请求参数
     */
    private String requestParams;

    /**
     * 响应内容
     */
    private String responseContent;

    /**
     * HTTP状态码
     */
    private Integer httpStatus;

    public LogisticsApiException(String message) {
        super(message);
        this.errorMessage = message;
    }

    public LogisticsApiException(Integer errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.errorMessage = message;
    }

    public LogisticsApiException(Integer errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.errorMessage = message;
    }

    public LogisticsApiException(String message, Throwable cause) {
        super(message, cause);
        this.errorMessage = message;
    }

    /**
     * 构建详细的异常信息
     */
    public static LogisticsApiException build(Integer errorCode, String errorMessage, 
                                               String apiUrl, String requestParams, 
                                               String responseContent, Integer httpStatus) {
        LogisticsApiException exception = new LogisticsApiException(errorCode, errorMessage);
        exception.setApiUrl(apiUrl);
        exception.setRequestParams(requestParams);
        exception.setResponseContent(responseContent);
        exception.setHttpStatus(httpStatus);
        return exception;
    }

    /**
     * 获取详细的错误信息
     */
    public String getDetailMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("【物流接口调用异常】\n");
        if (errorCode != null) {
            sb.append("错误码: ").append(errorCode).append("\n");
        }
        sb.append("错误消息: ").append(errorMessage).append("\n");
        if (httpStatus != null) {
            sb.append("HTTP状态码: ").append(httpStatus).append("\n");
        }
        if (apiUrl != null) {
            sb.append("接口地址: ").append(apiUrl).append("\n");
        }
        if (requestParams != null) {
            sb.append("请求参数: ").append(requestParams.length() > 500 ? 
                requestParams.substring(0, 500) + "..." : requestParams).append("\n");
        }
        if (responseContent != null) {
            sb.append("响应内容: ").append(responseContent.length() > 500 ? 
                responseContent.substring(0, 500) + "..." : responseContent).append("\n");
        }
        return sb.toString();
    }

    // Getters and Setters
    public Integer getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(Integer errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getRequestParams() {
        return requestParams;
    }

    public void setRequestParams(String requestParams) {
        this.requestParams = requestParams;
    }

    public String getResponseContent() {
        return responseContent;
    }

    public void setResponseContent(String responseContent) {
        this.responseContent = responseContent;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public void setHttpStatus(Integer httpStatus) {
        this.httpStatus = httpStatus;
    }
}

