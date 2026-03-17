package org.bsq.tms.fee.integration.consumer.handler;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICustomerPushDataRecordService;
import org.bsq.tms.common.task.entity.PushDataRecord;
import org.bsq.tms.common.task.vo.PushDataRecordResultVO;
import org.bsq.tms.common.utils.FeishuUtil;
import org.bsq.tms.fee.common.annotation.UseApiToken;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePrcAddRequestDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePrcAddResponseDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePrcDisableRequestDTO;
import org.bsq.tms.fee.modules.pricecard.service.IEccangPriceCardBindingLogService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * @author: William
 * @description:
 * @date: 2025/11/1
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RefreshScope
public class EcPushPrcAddConfigHandler implements ICustomerPushDataRecordService {

    /**
     * 带签名功能的RestTemplate（必须使用）
     */
    private final RestTemplate logisticsRestTemplate;

    /**
     * 第三方仓库价卡添加接口地址（从配置文件读取）
     */
    @Value("${ecang.prcAddUrl:https://uat-api.saas.eccangtms.com/open-api/prc-warehouse/add}")
    private String addApiUrl;

    @Value("${ecang.warn.webhookUrl:https://open.feishu.cn/open-apis/bot/v2/hook/5c19fec3-38c9-48d7-a699-6f21ca534360}")
    private String ecPrcWarnWebhookUrl;

    @Value("${ecang.warn.webhookSign:zBOkdxImFLXaC7cJQiwbBf}")
    private String ecPrcWarnWebhookSign;

    private final IEccangPriceCardBindingLogService eccangPriceCardBindingLogService;


    @Override
    @UseApiToken
    public PushDataRecordResultVO invoke(PushDataRecord pushDataRecord) {
        log.info("同步价卡至易仓-添加配置 invoke {}", pushDataRecord);
        PushDataRecordResultVO result = new PushDataRecordResultVO();


        String pushData = pushDataRecord.getPushData();
        if (StringUtils.isEmpty(pushData)) {
            log.error("同步价卡至易仓-配置失败, 请求参数不能为为空");
            return result;
        }
        WarehousePrcAddRequestDTO requestDTO = JSON.parseObject(pushData, WarehousePrcAddRequestDTO.class);

        // 构建HTTP请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 构建HTTP请求体
        HttpEntity<String> requestEntity = new HttpEntity<>(pushData, headers);

        // 使用带签名的RestTemplate调用接口（已配置连接池+签名拦截器）
        ResponseEntity<String> responseEntity = logisticsRestTemplate.postForEntity(
                addApiUrl, requestEntity, String.class
        );

        String responseBody = responseEntity.getBody();
        result.setResponseMsg(responseBody);

        // 检查HTTP状态码
        if (responseEntity.getStatusCode() != HttpStatus.OK) {
            sendFeishuMessage(responseBody);
            result.setTaskStatusEnum(TaskStatusEnum.FAILED);
            return result;
        }

        log.info("仓库价卡添加配置接口调用成功，响应内容：{}", responseBody);


        // 解析响应结果
        WarehousePrcAddResponseDTO responseDTO = JSON.parseObject(responseBody, WarehousePrcAddResponseDTO.class);

        // 检查业务响应是否成功
        if (responseDTO.getSuccess() == null || !responseDTO.getSuccess()) {
            sendFeishuMessage(responseBody);
            result.setTaskStatusEnum(TaskStatusEnum.FAILED);
            return result;
        }

        WarehousePrcDisableRequestDTO resp = JSON.parseObject(JSON.toJSONString(responseDTO.getResult()), WarehousePrcDisableRequestDTO.class);

        // 软删除历史绑定记录
        eccangPriceCardBindingLogService.softDeleteHistoryBindings(requestDTO.getPriceCardId(), requestDTO.getWarehouseId());

        // 创建新的绑定记录
        eccangPriceCardBindingLogService.createBinding(requestDTO.getPriceCardId(), requestDTO.getWarehouseId(), resp.getId());
        result.setTaskStatusEnum(TaskStatusEnum.COMPLETED);
        return result;
    }

    private void sendFeishuMessage(String responseBody) {
        // 发送飞书告警消息
        String title = "调用或处理仓库价卡添加配置接口失败";
        String body = String.format("易仓价卡添加配置接口响应: %s", responseBody);
        FeishuUtil.sendErrorMessage(ecPrcWarnWebhookUrl, ecPrcWarnWebhookSign, title, body, null);
    }
}
