package org.bsq.tms.fee.modules.ecang.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.common.exception.LogisticsApiException;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.common.util.ECangApiClient;
import org.bsq.tms.fee.common.util.EcangSignUtil;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;
import org.bsq.tms.fee.modules.base.service.IBaseExchangeRateService;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangApiResponse;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangCurrencyRequestDTO;
import org.bsq.tms.fee.modules.ecang.service.EcCurrencyRateService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @Author：qh --- @Date：2025/11/5  15:35
 */
@Service
@Slf4j
public class EcCurrencyRateServiceImpl implements EcCurrencyRateService {

    @Resource
    private IBaseExchangeRateService baseExchangeRateService;
    @Resource
    private ECangApiClient eCangApiClient;
    @Resource
    private EcangSignUtil ecangSignUtil;

    private final static String requestUrl = "https://openapi-web.eccang.com/openApi/api/unity";

    @Override
    public void pushCurrencyRate(String currencyCode, String transCurrencyCode) {
        if (StringUtils.isBlank(currencyCode)) {
            log.error("货币编码为空!");
            return;
        }
        List<BaseExchangeRate> rates = baseExchangeRateService.getLatestEffectiveRateList(currencyCode, transCurrencyCode);
        if (CollUtil.isEmpty(rates)){
            log.error("没有匹配的货币列表");
            return;
        }
        //取最小时间
        LocalDateTime localDateTime = rates.stream().map(BaseExchangeRate::getEffectiveDate)
                .min(LocalDateTime::compareTo).orElse(LocalDateTime.now());
        
        // 如果最小时间小于前一个月的第一天，则设置为前一个月的第一天
        LocalDateTime firstDayOfLastMonth = LocalDateTime.now().minusMonths(1).withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        if (localDateTime.isBefore(firstDayOfLastMonth)) {
            localDateTime = firstDayOfLastMonth;
        }

        EcangCurrencyRequestDTO requestDTO = new EcangCurrencyRequestDTO();

        List<EcangCurrencyRequestDTO.Currency> currencyList = new ArrayList<>();
        requestDTO.setStartDay(DateUtils.getStartOfDayString(localDateTime));
        requestDTO.setEndDay(DateUtils.getEndOfDayString(localDateTime.plusDays(30)));

        rates.forEach(item -> {
            EcangCurrencyRequestDTO.Currency currency = new EcangCurrencyRequestDTO.Currency();
            currency.setCurrency(item.getTransactioncurrency());
            currency.setCurrencyRate(item.getExchangerate());
            currencyList.add( currency);
        });

        requestDTO.setCurrency(currencyList);
        requestDTO.setInterfaceMethod("editCurrency");
        String body = ecangSignUtil.getSign(requestDTO);
        EcangApiResponse response = eCangApiClient.doPost(requestUrl, body);
        // 检查HTTP响应是否成功
        if (!response.isSuccess()){
            log.error("请求失败:{}", response.getMessage());
            throw LogisticsApiException.build(
                    Integer.parseInt(response.getCode()),
                    "HTTP状态码异常：" + response.getCode(),
                    requestUrl,
                    body,
                    response.toString() ,
                    Integer.parseInt(response.getCode())
            );
        }

        // 检查业务响应是否成功
        if (!Objects.equals("200", response.getCode())){
            log.error("业务响应异常,响应码:{},错误信息:{}",response.getCode(),response.getMessage());
            XxlJobLogger.log("业务响应异常,,url:{}:,响应码:{},错误信息:{}",requestUrl,response.getCode(),response.getMessage());
        }

        log.info("请求成功,响应:{}", response.getRaw());
        XxlJobLogger.log("请求成功,url:{},响应:{}",requestUrl, response.getRaw());
    }
}
