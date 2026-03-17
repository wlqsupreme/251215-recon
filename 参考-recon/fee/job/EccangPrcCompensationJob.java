package org.bsq.tms.fee.job;

import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.IPushDataRecordService;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.integration.consumer.MQConstants;
import org.springframework.stereotype.Component;

/**
 * @author: William
 * @description: 易仓价卡补偿任务
 * @date: 2025/11/6
 */
@Component
@Slf4j
public class EccangPrcCompensationJob {

    @Resource
    private IPushDataRecordService pushDataRecordService;


    @XxlJob("eccangPrcCompensationJob")
    public ReturnT<String> eccangPrcCompensationJob(String param) {
        XxlJobLogger.log("开始执行推送易仓价卡补偿任务");
        pushDataRecordService.retryPush(new JobTaskDefinition(PriceCardConstants.EC_ADD_CONFIG_PUSH, "推送易仓价卡补偿任务"),
                MQConstants.EXCHANGE, MQConstants.PUSH_EC_ADD_CONFIG_PUSH_ROUTING_KEY);

        pushDataRecordService.retryPush(new JobTaskDefinition(PriceCardConstants.EC_DISABLE_CONFIG_PUSH, "禁用易仓价卡补偿任务"),
                MQConstants.EXCHANGE, MQConstants.PUSH_EC_DISABLE_CONFIG_PUSH_ROUTING_KEY);
        XxlJobLogger.log("推送易仓价卡补偿任务执行结束");
        return ReturnT.SUCCESS;
    }
}