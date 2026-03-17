package org.bsq.tms.fee.common.config;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.bsq.tms.fee.integration.interceptor.LogisticsApiSignInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;

/**
 * 物流接口RestTemplate配置（带签名拦截器）
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Configuration
public class LogisticsRestTemplateConfig {

    @Autowired
    private CloseableHttpClient httpClient;

    @Autowired
    private LogisticsApiSignInterceptor signInterceptor;

    /**
     * 配置带认证功能的RestTemplate
     * 
     * 支持两种互斥的认证方式（通过配置文件控制）：
     * 1. API Token 方式：logistics.api.enableTokenAuth=true，会在请求体中添加 apiToken 参数
     * 2. 签名方式：logistics.api.enableTokenAuth=false，会使用传统的签名认证（appKey + sign）
     * 
     * 认证逻辑统一在 LogisticsApiSignInterceptor 中处理
     */
    @Bean(name = "logisticsRestTemplate")
    public RestTemplate logisticsRestTemplate() {
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory();
        factory.setHttpClient(httpClient);
        
        RestTemplate restTemplate = new RestTemplate(factory);
        
        // 添加认证拦截器
        restTemplate.setInterceptors(Collections.singletonList(signInterceptor));
        
        return restTemplate;
    }
}

