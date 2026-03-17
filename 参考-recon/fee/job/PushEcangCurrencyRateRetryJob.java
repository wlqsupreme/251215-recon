package org.bsq.tms.fee.job;

import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.impl.PushDataRecordService;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PushEcangCurrencyRateRetryJob {

    @Resource
    private PushDataRecordService pushDataRecordService;

    @XxlJob("pushEcangCurrencyRateRetryJob")
    public ReturnT<String>  pushEcangCurrencyRateRetryJob(String param) {
        XxlJobLogger.log("推送汇率至易仓重试定时任务 开始");
        pushDataRecordService.retryPush(new JobTaskDefinition("push_ec_currency_rate", "推送易仓汇率重试任务"),
                MQConstants.EXCHANGE, MQConstants.PUSH_EC_CURRENCY_RATE_ROUTING_KEY);
        XxlJobLogger.log("推送汇率至易仓重试定时任务 完成");
        return ReturnT.SUCCESS;
    }

}
