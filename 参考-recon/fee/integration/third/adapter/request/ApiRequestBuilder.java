package org.bsq.tms.fee.integration.third.adapter.request;

import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;
import org.springframework.http.HttpHeaders;
import java.util.Map;

/**
 * API请求构建器接口
 * 不同海外仓的适配器实现该接口，用于构建API请求
 */
public interface ApiRequestBuilder<T> {

    /**
     * 获取支持的仓库类型
     */
    WarehouseType getWarehouseType();

    /**
     * 构建请求头
     */
    HttpHeaders buildHeaders();

    /**
     * 构建请求体
     */
    T buildRequestBody(Map<String, Object> params, BillType billType);

    /**
     * 构建请求URL
     */
    String buildRequestUrl(String endpoint);
} 