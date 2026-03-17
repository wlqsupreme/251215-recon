package org.bsq.tms.fee.integration.third.adapter.response;

import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;
import java.util.Map;

/**
 * API响应解析器接口
 * 不同海外仓的适配器实现该接口，用于解析API响应
 */
public interface ApiResponseParser {

    /**
     * 获取支持的仓库类型
     */
    WarehouseType getWarehouseType();

    /**
     * 解析API响应
     * 
     * @param responseBody API响应体
     * @return 解析后的数据
     */
    Map<String, Object> parseResponse(String responseBody, BillType billType);

    /**
     * 检查响应状态
     * 
     * @param responseBody API响应体
     * @return 是否成功
     */
    boolean isResponseSuccess(String responseBody);

    /**
     * 获取错误信息
     * 
     * @param responseBody API响应体
     * @return 错误信息
     */
    String getErrorMessage(String responseBody);
} 