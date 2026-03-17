package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.json.JSONUtil;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICustomerPushDataRecordService;
import org.bsq.tms.common.task.entity.PushDataRecord;
import org.bsq.tms.common.task.vo.PushDataRecordResultVO;
import org.bsq.tms.fee.common.annotation.UseApiToken;
import org.bsq.tms.fee.common.util.ECangApiClient;
import org.bsq.tms.fee.common.util.EcangSignUtil;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangApiResponse;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangCurrencyRateDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangCurrencyRequestDTO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author: William
 * @description:
 * @date: 2025/11/1
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EcPushCurrencyRateHandler implements ICustomerPushDataRecordService {

    @Resource
    private ECangApiClient eCangApiClient;
    @Resource
    private EcangSignUtil ecangSignUtil;
    private final static String requestUrl = "https://openapi-web.eccang.com/openApi/api/unity";

    @Override
    @UseApiToken
    public PushDataRecordResultVO invoke(PushDataRecord pushDataRecord) {
        XxlJobLogger.log("推送汇率: {}", pushDataRecord);
        PushDataRecordResultVO result = new PushDataRecordResultVO();

        String pushData = pushDataRecord.getPushData();
        if (StringUtils.isEmpty(pushData)) {
            log.error("推送易仓汇率失败, 请求参数不能为为空");
            return result;
        }
        EcangCurrencyRateDTO currencyRateDTO = JSONUtil.toBean(pushData, EcangCurrencyRateDTO.class);

        EcangCurrencyRequestDTO requestDTO = new EcangCurrencyRequestDTO();

        List<EcangCurrencyRequestDTO.Currency> currencyList = new ArrayList<>();
        requestDTO.setStartDay(currencyRateDTO.getStartDay());
        requestDTO.setEndDay(currencyRateDTO.getEndDay());

        EcangCurrencyRequestDTO.Currency currency = new EcangCurrencyRequestDTO.Currency();
        currency.setCurrency(currencyRateDTO.getCurrency());
        currency.setCurrencyRate(currencyRateDTO.getCurrencyRate());
        currencyList.add(currency);

        requestDTO.setCurrency(currencyList);
        requestDTO.setInterfaceMethod("editCurrency");
        String body = ecangSignUtil.getSign(requestDTO);
        EcangApiResponse response = eCangApiClient.doPost(requestUrl, body);
        XxlJobLogger.log("业务响应,url:{}:,响应: {}",requestUrl,response);

        result.setResponseMsg(response.getRaw());

        // 检查HTTP响应是否成功
        if (!response.isSuccess()){
            // 检查HTTP状态码
            result.setTaskStatusEnum(TaskStatusEnum.FAILED);
            return result;
        }

        // 检查业务响应是否成功
        if (!Objects.equals("200", response.getCode())){
            log.error("业务响应异常,响应码:{},错误信息:{}",response.getCode(),response.getRaw());
            XxlJobLogger.log("业务响应异常,url:{}:,响应码:{},错误信息:{}",requestUrl,response.getCode(),response.getRaw());
            result.setTaskStatusEnum(TaskStatusEnum.FAILED);
            return result;
        }

        log.info("请求成功,响应:{}", response.getRaw());
        XxlJobLogger.log("请求成功,url:{},响应:{}",requestUrl, response.getRaw());
        result.setTaskStatusEnum(TaskStatusEnum.COMPLETED);
        return result;
    }


}
