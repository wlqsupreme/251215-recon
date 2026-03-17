package org.bsq.tms.fee.modules.ecang.service.impl;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.annotation.UseApiToken;
import org.bsq.tms.fee.common.exception.LogisticsApiException;
import org.bsq.tms.fee.common.exception.TrialDataSaveException;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialRequestDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialResponseDTO;
import org.bsq.tms.fee.modules.ecang.domain.entity.LogisticsTrialCalculation;
import org.bsq.tms.fee.modules.ecang.domain.entity.LogisticsTrialFee;
import org.bsq.tms.fee.modules.ecang.mapper.LogisticsTrialCalculationMapper;
import org.bsq.tms.fee.modules.ecang.mapper.LogisticsTrialFeeMapper;
import org.bsq.tms.fee.modules.ecang.service.LogisticsTrialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 物流试算服务实现类
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Slf4j
@Service
public class LogisticsTrialServiceImpl implements LogisticsTrialService {

    /**
     * 带签名功能的RestTemplate（必须使用）
     */
    @Autowired
    private RestTemplate logisticsRestTemplate;

    @Autowired
    private LogisticsTrialCalculationMapper trialCalculationMapper;

    @Autowired
    private LogisticsTrialFeeMapper trialFeeMapper;

    /**
     * 第三方物流试算接口地址（从配置文件读取）
     */
    @Value("${ecang.calculateUrl:https://uat-api.saas.eccangtms.com/open-api/order/calculate}")
    private String apiUrl;

    /**
     * 计算并保存物流试算结果
     * 
     * 使用 @UseApiToken 注解可以切换为 API Token 认证方式
     * 如果需要使用签名方式，删除 @UseApiToken 注解即可
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    // 添加此注解使用 API Token 方式，删除此注解使用签名方式
    public LogisticsTrialResponseDTO calculateAndSave(LogisticsTrialRequestDTO requestDTO) {
        // 1. 调用第三方接口获取数据
        LogisticsTrialResponseDTO responseDTO = calculate(requestDTO);

        // 2. 保存数据到数据库
        saveTrialData(requestDTO, responseDTO);

        return responseDTO;
    }

    @Override
    @UseApiToken
    public LogisticsTrialResponseDTO calculate(LogisticsTrialRequestDTO requestDTO) {
        String requestParams = JSON.toJSONString(requestDTO);
        
        log.info("开始调用物流试算接口，URL：{}，参数：{}", apiUrl, requestParams);

        try {
            // 构建HTTP请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // 构建HTTP请求体
            HttpEntity<String> requestEntity = new HttpEntity<>(requestParams, headers);

            // 使用带签名的RestTemplate调用接口（已配置连接池+签名拦截器）
            ResponseEntity<String> responseEntity = logisticsRestTemplate.postForEntity(
                apiUrl, requestEntity, String.class
            );

            // 检查HTTP状态码
            if (responseEntity.getStatusCode() != HttpStatus.OK) {
                throw LogisticsApiException.build(
                    responseEntity.getStatusCode().value(),
                    "HTTP状态码异常：" + responseEntity.getStatusCode(),
                    apiUrl,
                    requestParams,
                    responseEntity.getBody(),
                    responseEntity.getStatusCode().value()
                );
            }

            String responseBody = responseEntity.getBody();
            log.info("物流试算接口调用成功，响应内容：{}", responseBody);

            // 解析响应结果
            LogisticsTrialResponseDTO responseDTO = parseResponse(responseBody);

            // 检查业务响应是否成功
            if (responseDTO.getSuccess() == null || !responseDTO.getSuccess()) {
                throw LogisticsApiException.build(
                    responseDTO.getCode(),
                    "业务响应失败：" + responseDTO.getMessage(),
                    apiUrl,
                    requestParams,
                    responseBody,
                    200
                );
            }

            return responseDTO;

        } catch (Exception e) {
            log.error("调用或处理物流试算接口失败，URL：{}，参数：{}", apiUrl, requestParams, e);
            if (e instanceof LogisticsApiException) {
                throw (LogisticsApiException) e;
            }
            throw new LogisticsApiException("调用物流试算接口失败：" + e.getMessage(), e);
        }
    }

    /**
     * 解析接口响应
     */
    private LogisticsTrialResponseDTO parseResponse(String responseBody) {
        try {
            return JSON.parseObject(responseBody, LogisticsTrialResponseDTO.class);
        } catch (Exception e) {
            log.error("解析接口响应失败，响应内容：{}", responseBody, e);
            throw new LogisticsApiException("解析接口响应失败：" + e.getMessage(), e);
        }
    }

    /**
     * 保存试算数据到数据库（主表+子表）
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveTrialData(LogisticsTrialRequestDTO requestDTO, 
                              LogisticsTrialResponseDTO responseDTO) {
        if (responseDTO == null || CollectionUtils.isEmpty(responseDTO.getResult())) {
            log.warn("没有需要保存的试算数据");
            return;
        }

        // 生成批次号
        String batchNo = generateBatchNo();
        LocalDateTime now = LocalDateTime.now();

        List<LogisticsTrialCalculation> calculationList = new ArrayList<>();
        List<LogisticsTrialFee> feeList = new ArrayList<>();

        try {
            // 转换DTO为实体对象
            for (LogisticsTrialResponseDTO.PriceResultDTO resultDTO : responseDTO.getResult()) {
                // 构建主表数据
                LogisticsTrialCalculation calculation = buildCalculationEntity(
                    requestDTO, resultDTO, responseDTO, batchNo, now
                );
                calculationList.add(calculation);
            }

            // 批量插入主表数据
            if (!CollectionUtils.isEmpty(calculationList)) {
                int insertCount = trialCalculationMapper.batchInsert(calculationList);
                log.info("批量插入试算结果成功，批次号：{}，插入数量：{}", batchNo, insertCount);
            }

            // 构建子表数据（需要用到主表的自增ID）
            for (int i = 0; i < calculationList.size(); i++) {
                LogisticsTrialCalculation calculation = calculationList.get(i);
                LogisticsTrialResponseDTO.PriceResultDTO resultDTO = responseDTO.getResult().get(i);
                
                if (!CollectionUtils.isEmpty(resultDTO.getFeeList())) {
                    for (LogisticsTrialResponseDTO.FeeItemDTO feeItemDTO : resultDTO.getFeeList()) {
                        LogisticsTrialFee fee = buildFeeEntity(
                            feeItemDTO, calculation, batchNo, now
                        );
                        feeList.add(fee);
                    }
                }
            }

            // 批量插入子表数据
            if (!CollectionUtils.isEmpty(feeList)) {
                int insertCount = trialFeeMapper.batchInsert(feeList);
                log.info("批量插入费用明细成功，批次号：{}，插入数量：{}", batchNo, insertCount);
            }

        } catch (Exception e) {
            log.error("保存试算数据失败，批次号：{}", batchNo, e);
            throw new TrialDataSaveException(
                "保存试算数据失败：" + e.getMessage(), 
                batchNo, 
                calculationList.size(), 
                e
            );
        }
    }

    /**
     * 构建试算结果实体对象
     */
    private LogisticsTrialCalculation buildCalculationEntity(
            LogisticsTrialRequestDTO requestDTO,
            LogisticsTrialResponseDTO.PriceResultDTO resultDTO,
            LogisticsTrialResponseDTO responseDTO,
            String batchNo,
            LocalDateTime now) {
        
        LogisticsTrialCalculation calculation = new LogisticsTrialCalculation();
        calculation.setRequestBatchNo(batchNo);
        calculation.setCustomerNo(requestDTO.getCustomerNo());
        calculation.setRuleId(resultDTO.getRuleId());
        calculation.setRuleName(resultDTO.getRuleName());
        calculation.setRequestProductCode(requestDTO.getProductCode());
        calculation.setProductCode(resultDTO.getProductCode());
        calculation.setProductName(resultDTO.getProductName());
        calculation.setProductNameLang2(resultDTO.getProductNameLang2());
        calculation.setCurrencyCode(resultDTO.getCurrencyCode());
        calculation.setTotalPrice(convertToBigDecimal(resultDTO.getTotalPrice()));
        calculation.setTotalRmbPrice(convertToBigDecimal(resultDTO.getTotalRmbPrice()));
        calculation.setChargedWeight(convertToBigDecimal(resultDTO.getChargedWeight()));
        calculation.setWeightSizeUnit(resultDTO.getWeightSizeUnit());
        calculation.setEffectiveTime(resultDTO.getEffectiveTime());
        calculation.setIncomeZdName(resultDTO.getIncomeZdName());
        calculation.setRemoteFlag(resultDTO.getRemoteFlag() != null && resultDTO.getRemoteFlag() ? 1 : 0);
        calculation.setFeeDeviation(resultDTO.getFeeDeviation() != null && resultDTO.getFeeDeviation() ? 1 : 0);
        calculation.setCreatedTime(now);
        calculation.setUpdatedTime(now);
        calculation.setIsDeleted(0);
        calculation.setUpdatedBy("system");
        calculation.setCreatedBy("system");
        
        return calculation;
    }

    /**
     * 构建费用明细实体对象
     */
    private LogisticsTrialFee buildFeeEntity(
            LogisticsTrialResponseDTO.FeeItemDTO feeItemDTO,
            LogisticsTrialCalculation calculation,
            String batchNo,
            LocalDateTime now) {
        
        LogisticsTrialFee fee = new LogisticsTrialFee();
        fee.setTrialCalculationId(calculation.getId());
        fee.setRequestBatchNo(batchNo);
        fee.setUnitPrice(convertToBigDecimal(feeItemDTO.getUnitPrice()));
        fee.setProductCode(calculation.getProductCode());
        fee.setExpenseType(feeItemDTO.getExpenseType());
        fee.setExpenseTypeDictText(feeItemDTO.getExpenseType_dictText());
        fee.setExpenseAmount(convertToBigDecimal(feeItemDTO.getExpenseAmount()));
        fee.setRmbAmount(convertToBigDecimal(feeItemDTO.getRmbAmount()));
        fee.setCurrencyCode(feeItemDTO.getCurrencyCode());
        fee.setCurrencyRate(convertToBigDecimal(feeItemDTO.getCurrencyRate()));
        fee.setCreatedTime(now);
        fee.setUpdatedTime(now);
        fee.setIsDeleted(0);
        fee.setUpdatedBy("system");
        fee.setCreatedBy("system");
        return fee;
    }

    /**
     * 转换Double为BigDecimal
     */
    private BigDecimal convertToBigDecimal(Double value) {
        if (value == null) {
            return null;
        }
        return BigDecimal.valueOf(value);
    }

    /**
     * 生成批次号
     */
    private String generateBatchNo() {
        return "TRIAL_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }
}

