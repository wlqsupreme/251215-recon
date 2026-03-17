package org.bsq.tms.fee.common.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangApiResponse;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Component
public class ECangApiClient {

    @Resource
    private  RestTemplate commonRestTemplate;
    
    /**
     * 构建请求头
     */
    public static HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Accept", "application/json");
        return headers;
    }

    /**
     * POST请求
     */
    public EcangApiResponse doPost(String url, String body) {
        try {
            HttpHeaders headers = buildHeaders();
            HttpEntity<String> requestEntity = new HttpEntity<>(body, headers);
            
            log.info("发送POST请求 - URL: {}, Body: {}", url, body);
            
            ResponseEntity<String> responseEntity = commonRestTemplate.exchange(
                url, HttpMethod.POST, requestEntity, String.class);
            
            return buildResponse(responseEntity);
            
        } catch (Exception e) {
            log.error("POST请求失败 - URL: {}, Error: {}", url, e.getMessage(), e);
            return EcangApiResponse.failure(500, e.getMessage());
        }
    }
    

    
    /**
     * GET请求
     */
    public EcangApiResponse doGet(String url) {
        try {
            HttpHeaders headers = buildHeaders();
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);
            
            log.info("发送GET请求 - URL: {}", url);
            
            ResponseEntity<String> responseEntity = commonRestTemplate.exchange(
                url, HttpMethod.GET, requestEntity, String.class);
            
            return buildResponse(responseEntity);
            
        } catch (Exception e) {
            log.error("GET请求失败 - URL: {}, Error: {}", url, e.getMessage(), e);
            return EcangApiResponse.failure(500, e.getMessage());
        }
    }
    
    /**
     * GET请求（带查询参数）
     */
    public EcangApiResponse doGet(String url, Map<String, Object> params) {
        try {
            String fullUrl = buildUrlWithParams(url, params);
            return doGet(fullUrl);
            
        } catch (Exception e) {
            log.error("GET请求失败 - URL: {}, Error: {}", url, e.getMessage(), e);
            return EcangApiResponse.failure(500, e.getMessage());
        }
    }
    
    /**
     * 构建响应对象
     */
    private EcangApiResponse buildResponse(ResponseEntity<String> responseEntity) {
        HttpStatusCode statusCode = responseEntity.getStatusCode();
        String body = responseEntity.getBody();
        
        EcangApiResponse result = new EcangApiResponse();
        result.setRaw(body);
        result.setSuccess(true);
        
        if (statusCode.is2xxSuccessful()) {
            try {
                // 解析为JSONObject
                JSONObject jsonObject = JSON.parseObject(body);
 
                result.setCode(jsonObject.getString("code"));
                result.setMessage(jsonObject.getString("message"));
                result.setTimestamp(jsonObject.getLong("timestamp"));
                result.setVersion(jsonObject.getString("version"));
                result.setNonceStr(jsonObject.getString("nonce_str"));
                result.setSignType(jsonObject.getString("sign_type"));
                result.setSign(jsonObject.getString("sign"));
                result.setBizContent(jsonObject.getString("biz_content"));


            } catch (Exception e) {
                log.warn("响应数据解析失败,Body: {}", body, e);
                result.setCode("500");
                result.setMessage("响应数据解析失败: " + e.getMessage());
            }
        } else {
            result.setSuccess(false);
            result.setCode(String.valueOf(statusCode.value()));
            result.setMessage("HTTP错误: " + statusCode.value());
        }
        
        log.debug("请求响应 - Code: {}, 成功: {}", result.getCode(), result.isSuccess());
        return result;
    }
    
    /**
     * 构建带参数的URL
     */
    private static String buildUrlWithParams(String url, Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return url;
        }
        
        StringBuilder urlBuilder = new StringBuilder(url);
        if (!url.contains("?")) {
            urlBuilder.append("?");
        } else {
            urlBuilder.append("&");
        }
        
        boolean first = true;
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (!first) {
                urlBuilder.append("&");
            }
            urlBuilder.append(entry.getKey())
                     .append("=")
                     .append(entry.getValue());
            first = false;
        }
        
        return urlBuilder.toString();
    }
}