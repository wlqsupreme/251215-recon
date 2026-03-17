package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;

/**
 * 物流接口请求包装类（用于签名）
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */

public class LogisticsApiRequest {

    private String version = "v1.0.0";

    @JSONField(name = "version")
    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    @JSONField(name = "timestamp")
    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    @JSONField(name = "nonce_str")
    public String getNonceStr() {
        return nonceStr;
    }

    public void setNonceStr(String nonceStr) {
        this.nonceStr = nonceStr;
    }

    @JSONField(name = "service_id")
    public String getServiceId() {
        return serviceId;
    }

    public void setServiceId(String serviceId) {
        this.serviceId = serviceId;
    }

    @JSONField(name = "sign_type")
    public String getSignType() {
        return signType;
    }

    public void setSignType(String signType) {
        this.signType = signType;
    }

    @JSONField(name = "app_key")
    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    @JSONField(name = "charset")
    public String getCharset() {
        return charset;
    }

    public void setCharset(String charset) {
        this.charset = charset;
    }

    @JSONField(name = "interface_method")
    public String getInterfaceMethod() {
        return interfaceMethod;
    }

    public void setInterfaceMethod(String interfaceMethod) {
        this.interfaceMethod = interfaceMethod;
    }

    @JSONField(name = "biz_content")
    public String getBizContent() {
        return bizContent;
    }

    public void setBizContent(String bizContent) {
        this.bizContent = bizContent;
    }
    @JSONField(name = "sign")
    public String getSign() {
        return sign;
    }

    public void setSign(String sign) {
        this.sign = sign;
    }

    /**
     * 时间戳（秒）
     */
    private Long timestamp;

    /**
     * 随机字符串
     */

    private String nonceStr;


    private String serviceId;

    /**
     * 签名类型（MD5/SHA256）
     */

    private String signType;

    private String appKey;

    private String charset = "utf-8";

    private String interfaceMethod;
    /**
     * 业务内容（JSON字符串）
     */
    private String bizContent;
    /**
     * 签名
     */
    private String sign;
}

