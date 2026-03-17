package org.bsq.tms.fee.job;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICustomerJobTaskService;
import org.bsq.tms.common.service.IJobTaskInfoService;
import org.bsq.tms.common.task.entity.JobTaskInfo;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.fee.job.dto.JobConditionParam;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;
import org.bsq.tms.fee.modules.accrual.processor.RentAccrualProcessor;
import org.bsq.tms.fee.modules.accrual.schedule.AccrualScheduler;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * @author: William
 * @description:
 * @date: 2025/12/21
 */
@Component
@Slf4j
public class RentAccrualJob {

    // 日期格式
    private static final String DATE_FORMAT = "yyyy-MM-dd";

    @Resource
    private IJobTaskInfoService jobTaskInfoService;

    @Resource
    private RentAccrualProcessor rentAccrualProcessor;


    @XxlJob("syncRentAccrualJob")
    public ReturnT<String> syncRentAccrualJob(String param) {
        XxlJobLogger.log("开始执行仓租计提任务");
        jobTaskInfoService.invoke(new JobTaskDefinition("rent_accrual_job", "仓租计提任务"),
                param, new RentAccrualJobTask());
        XxlJobLogger.log("仓租计提任务执行完成");
        return ReturnT.SUCCESS;
    }

    class RentAccrualJobTask implements ICustomerJobTaskService {
        @Override
        public void invoke(JobTaskDefinition taskDefinition, String json, JobTaskInfo taskInfo) {
            XxlJobLogger.log("开始执行仓租计提任务，参数：{}", json);
            
            // 解析参数条件
            JobConditionParam conditionParam = parseConditionParam(json);
            
            // 解析日期参数（兼容旧格式）
            List<LocalDate> dateList = parseLocalDateParam(json, conditionParam);
            
            if (dateList.isEmpty() && conditionParam != null && 
                (conditionParam.getIds() != null && !conditionParam.getIds().isEmpty() ||
                 conditionParam.getInvoiceNos() != null && !conditionParam.getInvoiceNos().isEmpty())) {
                // 如果只有条件参数没有日期，使用条件参数中的时间区间或默认当天
                LocalDate defaultDate = LocalDate.now();
                if (conditionParam.getStartTime() != null) {
                    try {
                        defaultDate = LocalDate.parse(conditionParam.getStartTime().substring(0, 10));
                    } catch (Exception e) {
                        // 忽略解析错误，使用默认值
                    }
                }
                dateList.add(defaultDate);
            }
            
            if (dateList.isEmpty()) {
                XxlJobLogger.log("未指定日期参数，默认处理当天数据");
                dateList.add(LocalDate.now());
            }
            
            dateList.forEach(date -> {
                XxlJobLogger.log("开始执行仓租日计提任务，日期：{}", date);
                AccrualTaskContext context = new AccrualTaskContext();
                // 构建任务内容
                buildTaskContent(date, context, conditionParam);
                rentAccrualProcessor.processRentAccrual(context);
                XxlJobLogger.log("仓租日计提任务执行完成，日期：{}", date);
            });
        }

    }

    private void buildTaskContent(LocalDate billingDate, AccrualTaskContext context, JobConditionParam conditionParam) {
        context.setTaskId(AccrualScheduler.generateTaskId());
        context.setSourceType(SourceTypeEnum.RENT);
        context.setBillingDateStart(billingDate);
        context.setBillingDateEnd(billingDate);
        context.setOperator(UserContext.SYSTEM);
        context.setIsRetry(false);
        context.setStartedAt(LocalDateTime.now());
        context.setTraceId(UUID.randomUUID().toString());
        context.setTriggerMode(TriggerModeEnum.CRON);
        
        // 将条件参数存储到扩展参数中，供数据提取器使用
        if (conditionParam != null) {
            context.getExtParams().put("conditionParam", conditionParam);
        }
    }

    /**
     * 解析参数条件对象
     *
     * @param json 参数字符串（JSON格式）
     * @return 参数条件对象，如果解析失败或为空则返回null
     */
    private JobConditionParam parseConditionParam(String json) {
        if (StrUtil.isBlank(json)) {
            return null;
        }
        
        try {
            // 尝试解析为JSON对象
            JobConditionParam param = JSON.parseObject(json, JobConditionParam.class);
            if (param != null && (param.getIds() != null || param.getStartTime() != null || 
                param.getInvoiceNos() != null)) {
                return param;
            }
        } catch (Exception e) {
            // 如果不是JSON格式，返回null，继续使用旧格式解析
            log.debug("参数不是JSON格式，尝试旧格式解析: {}", json);
        }
        
        return null;
    }

    /**
     * 解析日期参数为 LocalDate 类型
     * 支持两种格式：
     * 1. 旧格式：'2024-06-01,2024-06-10' 或 '2024-06-01'
     * 2. 新格式：JSON对象中的startTime和endTime字段
     *
     * @param param 参数字符串
     * @param conditionParam 条件参数对象（可选）
     * @return LocalDate 列表
     */
    private List<LocalDate> parseLocalDateParam(String param, JobConditionParam conditionParam) {
        List<LocalDate> dateList = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        // 优先使用条件参数中的时间区间
        if (conditionParam != null && conditionParam.getStartTime() != null) {
            try {
                String startTime = conditionParam.getStartTime();
                String endTime = conditionParam.getEndTime();
                
                LocalDate startDate = LocalDate.parse(startTime.substring(0, 10), formatter);
                LocalDate endDate = endTime != null && !endTime.isEmpty() 
                    ? LocalDate.parse(endTime.substring(0, 10), formatter) 
                    : startDate;
                
                LocalDate currentDate = startDate;
                while (!currentDate.isAfter(endDate)) {
                    dateList.add(currentDate);
                    currentDate = currentDate.plusDays(1);
                }
                
                return dateList;
            } catch (Exception e) {
                log.warn("解析条件参数中的时间区间失败: {}", conditionParam.getStartTime(), e);
            }
        }

        // 兼容旧格式：日期字符串
        try {
            if (StrUtil.isNotBlank(param) && !param.trim().startsWith("{")) {
                String[] dates = param.split(StrUtil.COMMA);
                if (dates.length == 1) {
                    // 单个日期
                    LocalDate localDate = LocalDate.parse(dates[0].trim(), formatter);
                    dateList.add(localDate);
                } else if (dates.length == 2) {
                    // 日期范围
                    LocalDate startDate = LocalDate.parse(dates[0].trim(), formatter);
                    LocalDate endDate = LocalDate.parse(dates[1].trim(), formatter);

                    LocalDate currentDate = startDate;
                    while (!currentDate.isAfter(endDate)) {
                        dateList.add(currentDate);
                        currentDate = currentDate.plusDays(1);
                    }
                }
            }
        } catch (Exception e) {
            XxlJobLogger.log("解析日期参数失败：{}", param, e);
        }

        return dateList;
    }

}
