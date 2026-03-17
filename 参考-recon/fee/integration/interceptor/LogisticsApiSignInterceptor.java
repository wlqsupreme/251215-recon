package org.bsq.tms.fee.integration.interceptor;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.config.EcangProperties;
import org.bsq.tms.fee.common.context.AuthTypeContext;
import org.bsq.tms.fee.common.util.LogisticsApiSignUtil;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsApiRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 物流接口认证拦截器
 * 支持两种互斥的认证方式：
 * 1. API Token 方式：通过 @UseApiToken 注解标记方法，在请求体中添加 apiToken 参数
 * 2. 签名方式：不使用注解，使用传统的签名认证（appKey + timestamp + sign）
 * 
 * 通过方法注解控制使用哪种方式
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Slf4j
@Component
public class LogisticsApiSignInterceptor implements ClientHttpRequestInterceptor {

    @Autowired
    private EcangProperties logisticsApiProperties;

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, 
                                        ClientHttpRequestExecution execution) throws IOException {
        
        // 检查是否通过注解指定使用 API Token 认证方式
        if (AuthTypeContext.isUseApiToken()) {
            // 方式1：使用 API Token 认证（通过注解控制）
            return handleApiTokenAuth(request, body, execution);
        } else {
            // 方式2：使用签名认证（默认方式）
            return handleSignAuth(request, body, execution);
        }
    }
    
    /**
     * 处理 API Token 认证方式
     * 直接在请求体 JSON 中添加 apiToken 参数
     */
    private ClientHttpResponse handleApiTokenAuth(HttpRequest request, byte[] body, 
                                                   ClientHttpRequestExecution execution) throws IOException {
        try {
            // 获取参数名（从上下文）
            String paramName = AuthTypeContext.getParamName();
            if (!StringUtils.hasText(paramName)) {
                paramName = "apiToken"; // 默认参数名
            }
            
            // 检查配置的 token
            String token = logisticsApiProperties.getApiToken();
            if (!StringUtils.hasText(token)) {
                log.error("使用 API Token 认证方式，但未配置 logistics.api.token");
                throw new IOException("未配置 API Token");
            }
            
            // 解析原始请求体
            String originalBody = new String(body, StandardCharsets.UTF_8);
            log.info("使用 API Token 认证方式，原始请求内容：{}", originalBody);
            
            // 解析 JSON
            JSONObject jsonObject;
            if (StringUtils.hasText(originalBody)) {
                try {
                    jsonObject = JSON.parseObject(originalBody);
                } catch (Exception e) {
                    log.error("解析请求体失败：{}", originalBody, e);
                    throw new IOException("解析请求体失败：" + e.getMessage(), e);
                }
            } else {
                jsonObject = new JSONObject();
            }
            
            // 添加 apiToken 参数
            jsonObject.put(paramName, token);
            
            String newBody = jsonObject.toJSONString();
            byte[] newBodyBytes = newBody.getBytes(StandardCharsets.UTF_8);
            
            log.info("添加 {} 参数后的请求内容：{}", paramName, newBody);
            
            // 执行请求
            return execution.execute(request, newBodyBytes);
            
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            log.error("API Token 认证处理异常", e);
            throw new IOException("API Token 认证处理失败：" + e.getMessage(), e);
        }
    }
    
    /**
     * 处理签名认证方式
     * 将业务参数包装到 bizContent，添加签名字段
     */
    private ClientHttpResponse handleSignAuth(HttpRequest request, byte[] body, 
                                              ClientHttpRequestExecution execution) throws IOException {
        try {
            // 解析原始请求体
            String originalBody = new String(body, StandardCharsets.UTF_8);
            Object bizContent = JSON.parse(originalBody);
            
            log.info("使用签名认证方式，原始请求内容：{}", originalBody);

            // 生成签名参数
            Map<String, Object> signedParams = LogisticsApiSignUtil.generateSignedRequest(
                    bizContent,
                    logisticsApiProperties.getAppKey(),
                    logisticsApiProperties.getAppSecret()
            );

            // 构建新的请求体
            LogisticsApiRequest apiRequest = new LogisticsApiRequest();
            apiRequest.setAppKey(logisticsApiProperties.getAppKey());
            apiRequest.setTimestamp((Long) signedParams.get("timestamp"));
            apiRequest.setNonceStr((String) signedParams.get("nonceStr"));
            apiRequest.setSignType((String) signedParams.get("signType"));
            apiRequest.setBizContent((String) signedParams.get("bizContent"));
            apiRequest.setInterfaceMethod("getOrderTrailDetailList");
            String sign = LogisticsApiSignUtil.generateSign(apiRequest, logisticsApiProperties.getAppSecret());
            apiRequest.setSign(sign);
            String newBody = JSON.toJSONString(apiRequest);
            byte[] newBodyBytes = newBody.getBytes(StandardCharsets.UTF_8);
            
            log.info("签名后请求内容：{}", newBody);
            log.info("签名值：{}", apiRequest.getSign());
            
            // 执行请求
            return execution.execute(request, newBodyBytes);
            
        } catch (Exception e) {
            log.error("签名处理异常，请检查配置", e);
            // 签名失败时抛出异常，不允许不签名请求
            throw new IOException("签名处理失败：" + e.getMessage(), e);
        }
    }
}

