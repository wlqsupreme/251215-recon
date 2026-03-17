package org.bsq.tms.fee.integration.third.adapter.request;

import org.bsq.tms.fee.common.config.WarehouseConfig;
import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 恒健海外仓API请求构建器
 */
@Component
public class HengjianApiRequestBuilder implements ApiRequestBuilder<Map<String, Object>> {

    @Autowired
    private WarehouseConfig warehouseConfig;

    @Override
    public WarehouseType getWarehouseType() {
        return WarehouseType.HENGJIAN;
    }
    
    @Override
    public HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        
        // 获取恒健配置
        WarehouseConfig.WarehouseProperties hengjianConfig = warehouseConfig.getWarehouses()
                .get(WarehouseType.HENGJIAN.name().toLowerCase());
        
        if (hengjianConfig != null) {
            headers.set("Authorization", hengjianConfig.getApiKey());
            headers.set("Content-Type", "application/json");
        }
        
        return headers;
    }
    
    @Override
    public Map<String, Object> buildRequestBody(Map<String, Object> params, BillType billType) {
        Map<String, Object> requestBody = new HashMap<>();
        
        // 获取恒健配置
        WarehouseConfig.WarehouseProperties hengjianConfig = warehouseConfig.getWarehouses()
                .get(WarehouseType.HENGJIAN.name().toLowerCase());
            
        // 转换为Map
        requestBody.put("orgWarehouseCodes", hengjianConfig.getWarehouseCodes());
        requestBody.put("btChargeAt", hengjianConfig.getStartDate() + " ~ " + hengjianConfig.getEndDate());
        requestBody.put("page", (Integer) params.get("page"));
        requestBody.put("size", hengjianConfig.getPageSize());  
        return requestBody;
    }
    
    @Override
    public String buildRequestUrl(String endpoint) {
        // 获取恒健配置
        WarehouseConfig.WarehouseProperties hengjianConfig = warehouseConfig.getWarehouses()
                .get(WarehouseType.HENGJIAN.name().toLowerCase());
        
        if (hengjianConfig != null) {
            return hengjianConfig.getBaseUrl() + endpoint;
        }
        
        return null;
    }
} 