package org.bsq.tms.fee.integration.third.adapter.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 恒健海外仓API响应解析器
 */
@Component
public class HengjianApiResponseParser implements ApiResponseParser {
    
    private static final Logger logger = LoggerFactory.getLogger(HengjianApiResponseParser.class);
    
    @Override
    public WarehouseType getWarehouseType() {
        return WarehouseType.HENGJIAN;
    }
    
    @Override
    public Map<String, Object> parseResponse(String responseBody, BillType billType) {
        try {
            // 使用标准的ObjectMapper进行基础解析
            ObjectMapper objectMapper = new ObjectMapper();
            
            HengjianApiResponse hengjianResponse = objectMapper.readValue(responseBody, HengjianApiResponse.class);
            
            if (hengjianResponse != null && hengjianResponse.getData() != null) {
                logger.info("恒健API响应解析成功: 状态码={}, 消息={}, 总记录数={}, 总页数={}", 
                        hengjianResponse.getStatusCode(), 
                        hengjianResponse.getMessage(),
                        hengjianResponse.getData().getTotalElements(),
                        hengjianResponse.getData().getTotalPages());
                
                // 处理时间字段，将复杂对象转换为标准格式
                processTimeFields(hengjianResponse.getData().getContent());
                
                // 构建返回结果
                Map<String, Object> result = new HashMap<>();
                result.put("statusCode", hengjianResponse.getStatusCode());
                result.put("message", hengjianResponse.getMessage());
                result.put("success", hengjianResponse.getStatusCode() == 200);
                
                // 设置数据
                if (hengjianResponse.getData().getContent() != null) {
                    result.put("data", hengjianResponse.getData().getContent());
                } else {
                    result.put("data", new ArrayList<>());
                }
                
                return result;
            }
        } catch (Exception e) {
            logger.error("解析恒健API响应失败", e);
        }
        
        return new HashMap<>();
    }
    
    @Override
    public boolean isResponseSuccess(String responseBody) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            HengjianApiResponse hengjianResponse = objectMapper.readValue(responseBody, HengjianApiResponse.class);
            return hengjianResponse != null && hengjianResponse.getStatusCode() == 200;
        } catch (Exception e) {
            logger.error("检查恒健API响应状态失败: {}", e.getMessage(), e);
            return false;
        }
    }
    
    @Override
    public String getErrorMessage(String responseBody) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            HengjianApiResponse hengjianResponse = objectMapper.readValue(responseBody, HengjianApiResponse.class);
            if (hengjianResponse != null) {
                return hengjianResponse.getMessage();
            }
        } catch (Exception e) {
            logger.error("获取恒健API错误信息失败: {}", e.getMessage(), e);
        }
        return "解析错误信息失败";
    }
    
    /**
     * 处理时间字段，将复杂对象转换为标准格式
     */
    private void processTimeFields(List<Map<String, Object>> content) {
        if (content == null) return;
        
        for (Map<String, Object> item : content) {
            // 作业费相关时间字段
            processTimeField(item, "chargeAt");
            processTimeField(item, "settlementAt");
            processTimeField(item, "bookAt");
            
            // 仓储费相关时间字段
            processTimeField(item, "storageStartTime");
            processTimeField(item, "storageEndTime");
            processTimeField(item, "chargeAt"); // 仓储费可能也有计费时间
            processTimeField(item, "settlementAt"); // 仓储费可能也有结算时间
        }
    }
    
    /**
     * 处理单个时间字段
     */
    @SuppressWarnings("unchecked")
    private void processTimeField(Map<String, Object> item, String fieldName) {
        Object timeValue = item.get(fieldName);
        if (timeValue instanceof Map) {
            try {
                Map<String, Object> timeMap = (Map<String, Object>) timeValue;
                String formattedTime = convertTimeMapToString(timeMap);
                if (formattedTime != null) {
                    item.put(fieldName, formattedTime);
                    logger.debug("转换时间字段 {}: {} -> {}", fieldName, timeMap, formattedTime);
                }
            } catch (Exception e) {
                logger.warn("转换时间字段 {} 失败: {}", fieldName, e.getMessage());
            }
        } else if (timeValue instanceof String) {
            // 如果已经是字符串格式，验证格式是否正确
            String timeStr = (String) timeValue;
            if (isValidTimeFormat(timeStr)) {
                logger.debug("时间字段 {} 已经是标准格式: {}", fieldName, timeStr);
            } else {
                logger.warn("时间字段 {} 的字符串格式不正确: {}", fieldName, timeStr);
            }
        } else if (timeValue != null) {
            logger.warn("时间字段 {} 的格式不支持: {} (类型: {})", fieldName, timeValue, timeValue.getClass().getSimpleName());
        }
    }
    
    /**
     * 将时间Map转换为字符串
     */
    private String convertTimeMapToString(Map<String, Object> timeMap) {
        try {
            // 恒健API使用monthValue和dayOfMonth字段
            if (timeMap.containsKey("year") && timeMap.containsKey("monthValue") && timeMap.containsKey("dayOfMonth")) {
                int year = ((Number) timeMap.get("year")).intValue();
                int month = ((Number) timeMap.get("monthValue")).intValue();
                int day = ((Number) timeMap.get("dayOfMonth")).intValue();
                
                if (timeMap.containsKey("hour") && timeMap.containsKey("minute") && timeMap.containsKey("second")) {
                    int hour = ((Number) timeMap.get("hour")).intValue();
                    int minute = ((Number) timeMap.get("minute")).intValue();
                    int second = ((Number) timeMap.get("second")).intValue();
                    return String.format("%04d-%02d-%02d %02d:%02d:%02d", year, month, day, hour, minute, second);
                } else {
                    return String.format("%04d-%02d-%02d", year, month, day);
                }
            }
        } catch (Exception e) {
            logger.warn("转换时间Map失败: {}", e.getMessage());
        }
        return null;
    }
    
    /**
     * 验证时间字符串格式是否正确
     */
    private boolean isValidTimeFormat(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return false;
        }
        
        // 支持两种格式：
        // 1. "yyyy-MM-dd HH:mm:ss" - 完整日期时间格式
        // 2. "yyyy-MM-dd" - 仅日期格式
        
        String trimmedTime = timeStr.trim();
        
        // 检查完整日期时间格式 "yyyy-MM-dd HH:mm:ss"
        if (trimmedTime.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
            return true;
        }
        
        // 检查仅日期格式 "yyyy-MM-dd"
        if (trimmedTime.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return true;
        }
        
        return false;
    }
} 