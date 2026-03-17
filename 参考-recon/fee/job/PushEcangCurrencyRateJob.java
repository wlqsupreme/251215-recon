package org.bsq.tms.fee.job;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICustomerJobTaskService;
import org.bsq.tms.common.service.IJobTaskInfoService;
import org.bsq.tms.common.service.impl.PushDataRecordService;
import org.bsq.tms.common.task.entity.JobTaskInfo;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.common.task.vo.PushDataRecordVO;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;
import org.bsq.tms.fee.modules.base.service.IBaseExchangeRateService;
import org.bsq.tms.fee.modules.ecang.domain.dto.EcangCurrencyRateDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class PushEcangCurrencyRateJob {

    @Autowired
    private IJobTaskInfoService jobTaskInfoService;
    @Resource
    private PushDataRecordService pushDataRecordService;
    @Resource
    private IBaseExchangeRateService baseExchangeRateService;
    private static final String PUSH_EC_CURRENCY_RATE = "push_ec_currency_rate";


    class EcangCurrencyRateJobTask implements ICustomerJobTaskService {

        @Override
        public void invoke(JobTaskDefinition taskDefinition, String json, JobTaskInfo taskInfo) {
            json = StringUtils.isBlank( json) ? "CNY" : json;
            List<BaseExchangeRate> rates = baseExchangeRateService
                    .getLatestEffectiveRateList(json, PUSH_EC_CURRENCY_RATE);
            if (CollUtil.isEmpty(rates)){
                XxlJobLogger.log("没有匹配的货币列表");
                log.error("没有匹配的货币列表");
                return ;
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
                r.setBusinessId(item.getInternalId());
                pushDataRecordService.create(r);
            });
        }
    }

    @XxlJob("pushEcangCurrencyRateJob")
    public ReturnT<String>  pushEcangCurrencyRateJob(String param) {
        XxlJobLogger.log("推送汇率至易仓定时任务 开始");
        jobTaskInfoService.invoke(new JobTaskDefinition(PUSH_EC_CURRENCY_RATE, "推送易仓汇率任务"),
                param, new EcangCurrencyRateJobTask());
        XxlJobLogger.log("推送汇率至易仓定时任务 完成");
        return ReturnT.SUCCESS;
    }

}
