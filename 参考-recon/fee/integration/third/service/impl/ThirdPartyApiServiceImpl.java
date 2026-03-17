package org.bsq.tms.fee.integration.third.service.impl;

import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.config.WarehouseConfig;
import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;
import org.bsq.tms.fee.integration.third.adapter.IDataAdapter;
import org.bsq.tms.fee.integration.third.adapter.request.ApiRequestBuilder;
import org.bsq.tms.fee.integration.third.adapter.response.ApiResponseParser;
import org.bsq.tms.fee.integration.third.adapter.response.BaseApiResponse;
import org.bsq.tms.fee.integration.third.service.ThirdPartyApiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * @description:
 * @author: stan
 * @create: 2025-11-25 11:20
 */
@Service
public class ThirdPartyApiServiceImpl implements ThirdPartyApiService {
    private static final Logger logger = LoggerFactory.getLogger(ThirdPartyApiServiceImpl.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // 专门用于记录API响应体的logger
    private static final Logger apiResponseLogger = LoggerFactory.getLogger("API_RESPONSE");

    @Autowired
    private WarehouseConfig warehouseConfig;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private List<IDataAdapter> dataAdapters;

    @Autowired
    private List<ApiResponseParser> apiResponseParsers;

    @Autowired
    private List<ApiRequestBuilder> apiRequestBuilders;

    @Override
    public String syncBillDetails(WarehouseType warehouseType, BillType billType, String param) {
        logger.info("开始同步 {} 海外仓的 {} 账单明细",
                warehouseType, billType);
        try {
            // 获取海外仓配置
            WarehouseConfig.WarehouseProperties warehouse = warehouseConfig.getWarehouses().get(warehouseType.name().toLowerCase());
            if (warehouse == null) {
                return String.format("未找到海外仓 %s 的配置信息", warehouseType);
            }
            // 获取昨天的日期作为同步日期开始时间，当前时间作为结束时间
            LocalDate yesterday = LocalDate.now().minusDays(1);
            String startTime = yesterday.format(DATE_FORMATTER);
            String endTime = LocalDate.now().format(DATE_FORMATTER);
            // 如果传入了参数，则使用参数作为开始时间\结束时间
            if (StringUtils.isNotEmpty(param)) {
                String[] split = param.split(",");
                startTime = split[0];
                endTime = split[1];
            }
            warehouse.setStartDate(startTime);
            warehouse.setEndDate(endTime);

            // 获取对应的数据适配器
            IDataAdapter adapter = getDataAdapter(warehouseType);
            if (adapter == null) {
                return String.format("未找到海外仓 %s 的 %s 数据适配器", warehouseType, billType);
            }

            // 调用API获取数据
            int page = 1;
            boolean hasMoreData = true;
            int count = 0;
            while (hasMoreData) {
                logger.info("正在获取第 {} 页数据...", page);

                // 使用对应的请求构建器构建请求
                Object request = buildApiRequest(warehouse, billType, page, warehouseType);
                if (request == null) {
                    logger.error("构建API请求失败");
                    break;
                }

                BaseApiResponse<List<Map<String, Object>>> response = callApi(warehouse, billType, request, warehouseType);

                if (response == null) {
                    logger.error("API调用失败，响应为空");
                    break;
                }

                if (response.isFailed()) {
                    logger.error("API调用失败，响应: {}", response);
                    break;
                }

                List<Map<String, Object>> pageData = (List<Map<String, Object>>) response.getData();
                if (pageData == null || pageData.isEmpty()) {
                    logger.info("第 {} 页无数据，同步完成", page);
                    hasMoreData = false;
                } else {
                    count += pageData.size();
                    adapter.saveBillDetail(pageData, billType);
                    logger.info("第 {} 页获取到 {} 条数据", page, pageData.size());
                    page++;

                    // 避免API调用过于频繁
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }

            return String.format("同步成功，共处理 %d 条数据", count);

        } catch (Exception e) {
            logger.error("同步海外仓 {} 的 {} 账单明细失败", warehouseType, billType, e);
            return String.format("同步失败: %s", e.getMessage());
        }
    }

    /**
     * 调用API
     */
    private BaseApiResponse<List<Map<String, Object>>> callApi(WarehouseConfig.WarehouseProperties warehouse, BillType billType, Object request, WarehouseType warehouseType) {
        try {
            String endpoint;
            if (billType == BillType.OPERATION_FEE) {
                endpoint = warehouse.getOperationFeeEndpoint();
            } else if (billType == BillType.STORAGE_FEE) {
                endpoint = warehouse.getStorageFeeEndpoint();
            } else if (billType == BillType.BILL_DETAIL) {
                endpoint = warehouse.getOperationFeeEndpoint(); // 使用作业费端点作为账单明细端点
            } else {
                logger.error("不支持的账单类型: {}", billType);
                return null;
            }

            String url = warehouse.getBaseUrl() + endpoint;

            logger.info("调用API: {}", url);
            logger.info("请求参数: {}", request);

            ApiRequestBuilder builder = getApiRequestBuilder(warehouseType);
            HttpHeaders headers = builder.buildHeaders();

            // 创建请求实体
            org.springframework.http.HttpEntity<Object> entity = new org.springframework.http.HttpEntity<>(request, headers);

            // 先尝试获取原始响应来检查内容类型
            org.springframework.http.ResponseEntity<String> rawResponse = restTemplate.exchange(
                    url,
                    org.springframework.http.HttpMethod.POST,
                    entity,
                    String.class
            );

            logger.info("API响应状态: {}", rawResponse.getStatusCode());
            logger.info("API响应内容类型: {}", rawResponse.getHeaders().getContentType());

            // 将API响应体记录到专门的日志文件
            logApiResponse(warehouseType, billType, url, rawResponse.getBody());

            // 如果响应正常，使用对应的解析器来解析API响应
            if (rawResponse.getBody() != null) {
                // 根据海外仓类型获取对应的解析器
                ApiResponseParser parser = getApiResponseParser(warehouseType);
                if (parser != null) {
                    try {
                        Map<String, Object> parsedResponse = parser.parseResponse(rawResponse.getBody(), billType);
                        if (parsedResponse != null) {
                            logger.info("API响应解析成功，使用解析器: {}", parser.getClass().getSimpleName());

                            // 将Map转换为BaseApiResponse
                            BaseApiResponse<List<Map<String, Object>>> response = new BaseApiResponse<>();
                            response.setStatusCode((Integer) parsedResponse.get("statusCode"));
                            response.setMessage((String) parsedResponse.get("message"));
                            response.setSuccess((Boolean) parsedResponse.get("success"));

                            @SuppressWarnings("unchecked")
                            List<Map<String, Object>> data = (List<Map<String, Object>>) parsedResponse.get("data");
                            response.setData(data);

                            return response;
                        }
                    } catch (Exception e) {
                        logger.error("使用解析器 {} 解析API响应失败", parser.getClass().getSimpleName(), e);
                        return null;
                    }
                } else {
                    logger.error("未找到海外仓 {} 的API响应解析器", warehouseType);
                    return null;
                }
            }

            return null;

        } catch (org.springframework.web.client.UnknownContentTypeException e) {
            logger.error("API响应内容类型不匹配: {}", e.getMessage());
            return null;
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            logger.error("HTTP客户端错误: 状态码={}, 响应={}", e.getStatusCode(), e.getResponseBodyAsString());
            return null;
        } catch (org.springframework.web.client.HttpServerErrorException e) {
            logger.error("HTTP服务器错误: 状态码={}, 响应={}", e.getStatusCode(), e.getResponseBodyAsString());
            return null;
        } catch (Exception e) {
            logger.error("API调用异常", e);
            return null;
        }
    }

    /**
     * 获取数据适配器
     */
    private IDataAdapter getDataAdapter(WarehouseType warehouseType) {
        return dataAdapters.stream()
                .filter(adapter -> adapter.getWarehouseType() == warehouseType)
                .findFirst()
                .orElse(null);
    }

    /**
     * 获取API响应解析器
     */
    private ApiResponseParser getApiResponseParser(WarehouseType warehouseType) {
        return apiResponseParsers.stream()
                .filter(parser -> parser.getWarehouseType() == warehouseType)
                .findFirst()
                .orElse(null);
    }

    /**
     * 获取API请求构建器
     */
    private ApiRequestBuilder getApiRequestBuilder(WarehouseType warehouseType) {
        return apiRequestBuilders.stream()
                .filter(builder -> builder.getWarehouseType() == warehouseType)
                .findFirst()
                .orElse(null);
    }

    /**
     * 构建API请求
     */
    private Object buildApiRequest(WarehouseConfig.WarehouseProperties warehouse, BillType billType, int page, WarehouseType warehouseType) {
        ApiRequestBuilder builder = getApiRequestBuilder(warehouseType);
        if (builder != null) {
            Map<String, Object> params = new HashMap<>();
            params.put("page", page);
            params.put("pageSize", warehouse.getPageSize());
            params.put("startDate", warehouse.getStartDate());
            params.put("endDate", warehouse.getEndDate());
            params.put("billType", billType.name());
            return builder.buildRequestBody(params, billType);

        } else {
            logger.error("未找到海外仓 {} 的API请求构建器", warehouseType);
            return null;
        }
    }

    /**
     * 记录API响应体到专门的日志文件
     *
     * @param warehouseType 海外仓类型
     * @param billType 账单类型
     * @param url API请求URL
     * @param responseBody API响应体
     */
    private void logApiResponse(WarehouseType warehouseType, BillType billType, String url, String responseBody) {
        try {
            // 构建格式化的日志消息
            StringBuilder logMessage = new StringBuilder();
            logMessage.append("\n").append("=".repeat(80)).append("\n");
            logMessage.append("海外仓类型: ").append(warehouseType).append("\n");
            logMessage.append("账单类型: ").append(billType).append("\n");
            logMessage.append("API URL: ").append(url).append("\n");
            logMessage.append("响应体长度: ").append(responseBody != null ? responseBody.length() : 0).append(" 字符\n");
            logMessage.append("-".repeat(80)).append("\n");

            if (responseBody != null) {
                logMessage.append(responseBody);
            } else {
                logMessage.append("响应体为空");
            }

            logMessage.append("\n").append("=".repeat(80)).append("\n");

            // 使用专门的logger记录到api_response.log文件
            apiResponseLogger.info(logMessage.toString());

        } catch (Exception e) {
            logger.error("记录API响应日志失败: {}", e.getMessage(), e);
        }
    }

}
