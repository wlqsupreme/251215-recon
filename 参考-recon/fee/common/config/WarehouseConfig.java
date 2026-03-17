package org.bsq.tms.fee.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 海外仓配置类
 * 
 * 
 * 
 */
@Component
@ConfigurationProperties(prefix = "warehouse")
public class WarehouseConfig {
    
    private Map<String, WarehouseProperties> warehouses;
    
    public Map<String, WarehouseProperties> getWarehouses() {
        return warehouses;
    }
    
    public void setWarehouses(Map<String, WarehouseProperties> warehouses) {
        this.warehouses = warehouses;
    }
    
    public static class WarehouseProperties {
        private String baseUrl;
        private String operationFeeEndpoint;
        private String storageFeeEndpoint;
        private String apiKey;
        private String secretKey;
        private int timeout = 30000;
        private int maxRetries = 3;
        private int pageSize = 500;
        private String startDate;
        private String endDate;
        private List<String> warehouseCodes;
        
        // Getters and Setters
        public String getBaseUrl() {
            return baseUrl;
        }
        
        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }
        
        public String getOperationFeeEndpoint() {
            return operationFeeEndpoint;
        }
        
        public void setOperationFeeEndpoint(String operationFeeEndpoint) {
            this.operationFeeEndpoint = operationFeeEndpoint;
        }
        
        public String getStorageFeeEndpoint() {
            return storageFeeEndpoint;
        }
        
        public void setStorageFeeEndpoint(String storageFeeEndpoint) {
            this.storageFeeEndpoint = storageFeeEndpoint;
        }
        
        public String getApiKey() {
            return apiKey;
        }
        
        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }
        
        public String getSecretKey() {
            return secretKey;
        }
        
        public void setSecretKey(String secretKey) {
            this.secretKey = secretKey;
        }
        
        public int getTimeout() {
            return timeout;
        }
        
        public void setTimeout(int timeout) {
            this.timeout = timeout;
        }
        
        public int getMaxRetries() {
            return maxRetries;
        }
        
        public void setMaxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
        }

        public int getPageSize() {
            return pageSize;
        }

        public void setPageSize(int pageSize) {
            this.pageSize = pageSize;
        }

        public String getStartDate() {
            return startDate;
        }

        public void setStartDate(String startDate) {
            this.startDate = startDate;
        }

        public String getEndDate() {
            return endDate;
        }

        public void setEndDate(String endDate) {
            this.endDate = endDate;
        }

        public List<String> getWarehouseCodes() {
            return warehouseCodes;
        }

        public void setWarehouseCodes(List<String> warehouseCodes) {
            this.warehouseCodes = warehouseCodes;
        }
    }
} 