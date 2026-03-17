package org.bsq.tms.fee.job;

import com.alibaba.fastjson.JSONObject;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICustomerJobTaskService;
import org.bsq.tms.common.service.IJobTaskInfoService;
import org.bsq.tms.common.task.entity.JobTaskInfo;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.fee.common.util.TimeSplitUtil;
import org.bsq.tms.fee.modules.ecang.domain.dto.TimeRangeDTO;
import org.bsq.tms.fee.modules.ecang.service.AllotOrderTrialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

@Component
@Slf4j
public class SyncEcangAllotOrderTrialJob {

    @Autowired
    private IJobTaskInfoService jobTaskInfoService;

    @Resource
    private AllotOrderTrialService allotOrderTrialService;



    class EcangAllotOrderTrialJobTask implements ICustomerJobTaskService {

        @Override
        public void invoke(JobTaskDefinition taskDefinition, String json, JobTaskInfo taskInfo) {
            Date lastSuccessDate = taskInfo.getLastSuccessDate();
            String startTime = null;
            String endTime = null;
            Date currentDate = taskInfo.getCurrentTime();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            if(StringUtils.isNotBlank(json)) {
                JSONObject jsonObject = JSONObject.parseObject(json);
                if(jsonObject.getInteger("all") != 1) { // 全量拉取
                    startTime = simpleDateFormat.format(lastSuccessDate);
                    endTime = simpleDateFormat.format(currentDate);
                } else { // 指定时间拉取
                    startTime = jsonObject.getString("startTime");
                    endTime = jsonObject.getString("endTime");
                }
            }
            // 不传参数的话 按照增量拉取
            List<TimeRangeDTO> timeRangeDTOS = TimeSplitUtil.splitTimeByTwoHours(startTime, endTime);
            for (TimeRangeDTO timeRangeDTO : timeRangeDTOS) {
                try {
                    String start = timeRangeDTO.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    String end = timeRangeDTO.getEndTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    allotOrderTrialService.pullEcangAllotOrderTrialResult(start, end, null, 0);
                } catch (Exception e) {
                    log.error("同步易仓分仓日志失败", e);
                    XxlJobLogger.log("同步易仓分仓日志失败，原因：" + e);
                }
            }
        }
    }

    @XxlJob("syncEcangAllotOrderTrialJob")
    public ReturnT<String>  syncEcangAllotOrderTrialJob(String param) {
        XxlJobLogger.log("SyncEcangAllotOrderTrialJob start");
        jobTaskInfoService.invoke(new JobTaskDefinition("sync_ec_allocate_warehouse_log", "同步易仓分仓日志"), param, new EcangAllotOrderTrialJobTask());
        XxlJobLogger.log("SyncEcangAllotOrderTrialJob end");
        return ReturnT.SUCCESS;
    }

}
