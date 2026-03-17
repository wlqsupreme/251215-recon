package org.bsq.tms.fee.modules.ecang.controller;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.impl.PushDataRecordService;
import org.bsq.tms.common.task.vo.PushDataRecordVO;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;
import org.bsq.tms.fee.modules.base.service.IBaseExchangeRateService;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangCurrencyRateDTO;
import org.bsq.tms.fee.modules.ecang.service.EcCurrencyRateService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/ecCurrency")
@Tag(name = "易仓汇率接口", description = "易仓汇率测试接口")
public class ECangCurrencyController {

   @Resource
   private EcCurrencyRateService currencyRateService;
    @Resource
    private PushDataRecordService pushDataRecordService;
    @Resource
    private IBaseExchangeRateService baseExchangeRateService;

    private static final String PUSH_EC_CURRENCY_RATE = "push_ec_currency_rate";

    @GetMapping("/edit")
    @Operation(summary = "易仓汇率编辑", description = "易仓汇率编辑")
    public Result<String> pullCurrencyRate(){
        currencyRateService.pushCurrencyRate("CNY",null);
        return Result.ok("success");
    }

    @GetMapping("/push")
    @Operation(summary = "易仓汇率推送", description = "易仓汇率推送")
    public Result<String> pushCurrencyRate(){

        List<BaseExchangeRate> rates = baseExchangeRateService.getLatestEffectiveRateList("CNY", PUSH_EC_CURRENCY_RATE);
        if (CollUtil.isEmpty(rates)){
            return Result.error("没有匹配的货币列表");
        }

        rates.forEach(item -> {
            // mq发送消息 异步调用接口
            PushDataRecordVO r = new PushDataRecordVO();

            // 如果有效日期小于前一个月的第一天,则设置为前一个月的第一天
            LocalDateTime effectiveDate = item.getEffectiveDate();
            LocalDateTime firstDayOfLastMonth = LocalDateTime.now().minusMonths(1).withDayOfMonth(1).withHour(0)
                .withMinute(0).withSecond(0).withNano(0);
            if (effectiveDate.isBefore(firstDayOfLastMonth)) {
                effectiveDate = firstDayOfLastMonth;
            }

            EcangCurrencyRateDTO currencyRateDTO =
                EcangCurrencyRateDTO.builder().startDay(DateUtils.getStartOfDayString(effectiveDate))
                    .endDay(DateUtils.getEndOfDayString(effectiveDate.plusDays(30)))
                    .currency(item.getTransactioncurrency()).currencyRate(item.getExchangerate()).build();

            r.setPushData(JSON.toJSONString(currencyRateDTO));

            r.setTaskType(PUSH_EC_CURRENCY_RATE);
            r.setExchange(MQConstants.EXCHANGE);
            r.setRoutingKey(MQConstants.PUSH_EC_CURRENCY_RATE_ROUTING_KEY);
            r.setBusinessId(item.getId());
            pushDataRecordService.create(r);
        });
        return Result.ok("success");
    }
}
