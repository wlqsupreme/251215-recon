package org.bsq.tms.fee.modules.ecang.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.exception.LogisticsApiException;
import org.bsq.tms.fee.common.util.EcangSignUtil;
import org.bsq.tms.fee.modules.ecang.domain.dto.AllotOrderTrialRequestDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangBizContentDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangRequestDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangResponseDTO;
import org.bsq.tms.fee.modules.ecang.domain.entity.AllotOrderTrial;
import org.bsq.tms.fee.modules.ecang.domain.entity.AllotOrderTrialDetail;
import org.bsq.tms.fee.modules.ecang.mapper.AllotOrderTrialDetailMapper;
import org.bsq.tms.fee.modules.ecang.mapper.AllotOrderTrialMapper;
import org.bsq.tms.fee.modules.ecang.service.AllotOrderTrialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@Slf4j
@DS("jeecg-boot")
public class AllotOrderTrialServiceImpl implements AllotOrderTrialService {

    @Autowired
    private RestTemplate commonRestTemplate;

    @Resource
    private EcangSignUtil ecangSignUtil;

    @Resource
    private AllotOrderTrialMapper allotOrderTrialMapper;

    @Resource
    private AllotOrderTrialDetailMapper allotOrderTrialDetailMapper;

    @Value("${ecang.erpUrl:http://vip-openapi-web.eccang.com/openApi/api/unity}")
    private String requestUrl;

    @Override
    public void pullEcangAllotOrderTrialResult(String startTime, String endTime, Integer page, int successCount) {
        AllotOrderTrialRequestDTO requestDTO = new AllotOrderTrialRequestDTO();
        requestDTO.setStartTime(startTime);
        requestDTO.setEndTime(endTime);
        EcangRequestDTO ecangRequestDTO = new EcangRequestDTO();
        page = Objects.isNull(page) ? 1 : page;
        ecangRequestDTO.setPage(page);
        ecangRequestDTO.setPageSize(100);
        ecangRequestDTO.setCondition(requestDTO);
        ecangRequestDTO.setInterfaceMethod("getOrderTrailDetailList");
        try {
            // 构建HTTP请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String finalRequestParams = ecangSignUtil.getSign(ecangRequestDTO);
            // 构建HTTP请求体
            log.info("开始调用易仓分仓试算日志接口，URL：{}，参数：{}", requestUrl, finalRequestParams);
            HttpEntity<String> requestEntity = new HttpEntity<>(finalRequestParams, headers);
            // 使用带签名的RestTemplate调用接口（已配置连接池+签名拦截器）
            ResponseEntity<String> responseEntity = commonRestTemplate.postForEntity(
                    requestUrl, requestEntity, String.class
            );

            // 检查HTTP状态码
            if (responseEntity.getStatusCode() != HttpStatus.OK) {
                XxlJobLogger.log("HTTP状态码异常，responseEntity：{}", JSON.toJSONString(responseEntity));
                log.error("HTTP状态码异常，responseEntity：{}", JSON.toJSONString(responseEntity));
                throw LogisticsApiException.build(
                        responseEntity.getStatusCode().value(),
                        "HTTP状态码异常：" + responseEntity.getStatusCode(),
                        requestUrl,
                        finalRequestParams,
                        responseEntity.getBody(),
                        responseEntity.getStatusCode().value()
                );
            }

            String responseBody = responseEntity.getBody();
//            log.info("物流试算接口调用成功，响应内容：{}", responseBody);
            EcangResponseDTO responseDTO = JSONObject.parseObject(responseBody, EcangResponseDTO.class);
            // 解析响应结果
            // 检查业务响应是否成功
            if (!Objects.equals("200", responseDTO.getCode()) || !Objects.equals("Success", responseDTO.getMessage())) {
                XxlJobLogger.log("业务响应失败，responseDTO：{}", JSON.toJSONString(responseDTO));
                log.error("业务响应失败，responseDTO：{}", JSON.toJSONString(responseDTO));
                throw LogisticsApiException.build(
                        Integer.parseInt(responseDTO.getCode()),
                        "业务响应失败：" + responseDTO.getMessage(),
                        requestUrl,
                        JSON.toJSONString(ecangRequestDTO),
                        responseDTO.toString(),
                        200
                );
            }
            EcangBizContentDTO ecangBizContentDTO = JSONObject.parseObject(responseDTO.getBizContent(), EcangBizContentDTO.class);
            if (Objects.isNull(ecangBizContentDTO) || Objects.isNull(ecangBizContentDTO.getData())) {
                log.info("易仓分仓试算日志接口返回数据为空，忽略本次请求");
                return;
            }
            List<AllotOrderTrial> allotOrderTrials = BeanUtil.copyToList(ecangBizContentDTO.getData(), AllotOrderTrial.class);
            if (CollectionUtils.isEmpty(allotOrderTrials) || allotOrderTrials.isEmpty()) {
                log.info("易仓分仓试算日志接口返回数据为空，忽略本次请求");
                return;
            }
            int i = allotOrderTrialMapper.batchInsert(allotOrderTrials);
            List<AllotOrderTrialDetail> detailList = new ArrayList<>();
            for (AllotOrderTrial allotOrderTrial : allotOrderTrials) {
                extracted(detailList, allotOrderTrial.getId(), allotOrderTrial.getOperatingFeeJson(), 1);
                extracted(detailList, allotOrderTrial.getId(), allotOrderTrial.getPriceTrialJson(), 2);
            }
            XxlJobLogger.log("成功插入{}条分仓试算日志数据", i);
            page++;
            if (successCount == 0) {
                successCount = i;
            }
            log.info("本次请求成功插入{}条分仓试算日志数据，累计插入{}条分仓试算日志数据", i, successCount);
            XxlJobLogger.log("本次请求成功插入{}条分仓试算日志数据，累计插入{}条分仓试算日志数据", i, successCount);
            if (CollectionUtils.isNotEmpty(detailList)) {
                allotOrderTrialDetailMapper.batchInsert(detailList);
            }
            if (Objects.nonNull(ecangBizContentDTO.getTotal())) {
                Integer totalPage = Integer.parseInt(ecangBizContentDTO.getTotal()) / 100 + 1;
                if (page < totalPage) {
                    successCount = successCount + i;
                    pullEcangAllotOrderTrialResult(startTime, endTime, page, successCount);
                }
            }

        } catch (Exception e) {
            log.error("调用或处理物流试算接口失败，URL：{}", requestUrl, e);
            XxlJobLogger.log("调用或处理物流试算接口失败，URL：{}，异常信息：{}", requestUrl, e.getMessage());
        }
    }

    private void extracted(List<AllotOrderTrialDetail> detailList, Long allotOrderTrialId, String jsonData, Integer feeType) {
        if (StringUtils.isNotBlank(jsonData)) {
            try {
                JSONArray jsonArray = JSONArray.parseArray(jsonData);
                for (int j = 0; j < jsonArray.size(); j++) {
                    JSONObject jsonObject = jsonArray.getJSONObject(j);
                    AllotOrderTrialDetail detail = new AllotOrderTrialDetail();
                    detail.setAllotOrderTrailId(allotOrderTrialId);
                    detail.setFeeType(feeType);
                    detail.setExpenseType(StringUtils.isNotEmpty(jsonObject.getString("expenseType")) ? jsonObject.getString("expenseType") : "");
                    detail.setExpenseAmount(jsonObject.getBigDecimal("expenseAmount"));
                    detail.setUnitPrice(jsonObject.getBigDecimal("unitPrice"));
                    detail.setCurrencyCode(StringUtils.isNotEmpty(jsonObject.getString("currencyCode")) ? jsonObject.getString("currencyCode") : "");
                    detail.setRmbAmount(jsonObject.getBigDecimal("rmbAmount"));
                    detail.setCurrencyRate(jsonObject.getBigDecimal("currencyRate"));
                    detail.setRemark(StringUtils.isNotEmpty(jsonObject.getString("remark")) ? jsonObject.getString("remark") : "");
                    detail.setExpenseTypeDictText(StringUtils.isNotEmpty(jsonObject.getString("expenseType_dictText")) ? jsonObject.getString("expenseType_dictText") : "");
                    detailList.add(detail);
                }
            } catch (Exception e) {
                log.error("解析分仓试算日志数据失败，jsonData：{}", jsonData, e);
            }
        }
    }


}
