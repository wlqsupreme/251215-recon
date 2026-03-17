package org.bsq.tms.fee.common.config;

import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.util.Timeout;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * HTTP连接池配置
 * 用于调用第三方物流试算接口，提供连接复用，避免资源浪费
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Configuration
public class HttpClientPoolConfig {

    /**
     * 配置HTTP连接池管理器
     */
    @Bean
    public PoolingHttpClientConnectionManager poolingConnectionManager() {
        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
        // 最大连接数
        connectionManager.setMaxTotal(200);
        // 每个路由的最大连接数
        connectionManager.setDefaultMaxPerRoute(50);
        return connectionManager;
    }

    /**
     * 配置请求参数
     */
    @Bean
    public RequestConfig requestConfig() {
        return RequestConfig.custom()
                // 连接超时时间（10秒）
                .setConnectTimeout(Timeout.ofSeconds(180))
                // 从连接池获取连接的超时时间（5秒）
                .setConnectionRequestTimeout(Timeout.ofSeconds(180))
                // 数据传输超时时间（30秒，试算接口可能较慢）
                .setResponseTimeout(Timeout.ofSeconds(180))
                .build();
    }

    /**
     * 配置HttpClient
     */
    @Bean
    public CloseableHttpClient httpClient(PoolingHttpClientConnectionManager connectionManager, 
                                           RequestConfig requestConfig) {
        return HttpClientBuilder.create()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                // 连接池不够用时，阻塞等待
                .setConnectionManagerShared(true)
                .build();
    }

    /**
     * 配置RestTemplate，使用连接池
     */
    @Bean
    public RestTemplate commonRestTemplate(CloseableHttpClient httpClient) {
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory();
        factory.setHttpClient(httpClient);
        return new RestTemplate(factory);
    }
}

