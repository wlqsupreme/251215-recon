package org.bsq.tms.fee.job;

import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICustomerJobTaskService;
import org.bsq.tms.common.service.IJobTaskInfoService;
import org.bsq.tms.common.task.entity.JobTaskInfo;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;
import org.bsq.tms.fee.modules.accrual.schedule.AccrualScheduler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 出入库费用计提定时任务
 * 使用XXL-Job调度
 * 
 * <p>任务说明：
 * <ul>
 *   <li>任务名称：outboundAccrualJob</li>
 *   <li>执行时间：每天凌晨1点（在XXL-Job管理后台配置）</li>
 *   <li>计提范围：前一天的出入库费用</li>
 *   <li>数据范围：更新时间在当天最早计提时间到当前时间的数据</li>
 * </ul>
 */
@Component
@Slf4j
public class AccrualJob {

    @Autowired
    private IJobTaskInfoService jobTaskInfoService;
    
    @Autowired
    private AccrualScheduler accrualScheduler;
    
    private static final String ACCRUAL_TASK = "accrual_task";

    /**
     * 出入库计提任务执行器
     * 实现 ICustomerJobTaskService 接口，由框架统一管理任务执行
     */
    class AccrualJobTask implements ICustomerJobTaskService {

        @Override
        public void invoke(JobTaskDefinition taskDefinition, String json, JobTaskInfo taskInfo) {
            try {
                // 解析参数：计费日期（可选，默认为前一天）
                LocalDate billingDate;
                if (StringUtils.isNotBlank(json)) {
                    // 支持手动指定日期，格式：yyyy-MM-dd
                    billingDate = LocalDate.parse(json.trim());
                    XxlJobLogger.log("使用指定计费日期: {}", billingDate);
                } else {
                    // 默认计提前一天的数据
                    billingDate = LocalDate.now().minusDays(1);
                    XxlJobLogger.log("使用默认计费日期（前一天）: {}", billingDate);
                }

                log.info("========== 开始执行计提任务 ==========");
                log.info("计提 - 计费日期: {}", billingDate);
                XxlJobLogger.log("计提 - 计费日期: {}", billingDate);

                // 触发出入库计提任务
                List<String> taskIds = accrualScheduler.scheduleTask(
                        SourceTypeEnum.OUTBOUND,
                        billingDate,
                        null,  // 不指定仓库，计提所有仓库
                        TriggerModeEnum.CRON,  // 触发模式：定时任务
                        "system-xxljob",  // 操作人：XXL-Job定时任务
                        null

                );

                // 触发出仓租计提任务
                accrualScheduler.scheduleTask(
                        SourceTypeEnum.RENT,
                        billingDate,
                        null,  // 不指定仓库，计提所有仓库
                        TriggerModeEnum.CRON,  // 触发模式：定时任务
                        "system-xxljob",  // 操作人：XXL-Job定时任务
                        null
                );
                
                XxlJobLogger.log("创建计提任务成功，任务数量: {}, 任务IDs: {}", taskIds.size(), taskIds);

                log.info("========== 计提任务提交成功 ==========");
                XxlJobLogger.log("计提任务提交成功");

            } catch (Exception e) {
                log.error("计提任务执行失败", e);
                XxlJobLogger.log("计提任务执行失败: {}", e.getMessage());
                throw new RuntimeException("计提任务执行失败: " + e.getMessage(), e);
            }
        }
    }

    /**
     * 出入库费用日批计提任务
     * 
     * <p>执行策略：
     * <ul>
     *   <li>Cron表达式：0 0 1 * * ?（每天凌晨1点）</li>
     *   <li>调度方式：在XXL-Job管理后台配置</li>
     *   <li>参数格式：yyyy-MM-dd（可选，不传则计提前一天）</li>
     * </ul>
     *
     * @param param 任务参数（可选，格式：yyyy-MM-dd）
     * @return 任务执行结果
     */
    @XxlJob("accrualJob")
    public ReturnT<String> accrualJob(String param) {
        XxlJobLogger.log("计提任务 开始");
        log.info("计提任务 开始，参数: {}", param);
        
        try {
            jobTaskInfoService.invoke(
                    new JobTaskDefinition(ACCRUAL_TASK, "费用日批计提"),
                    param,
                    new AccrualJobTask()
            );
            
            XxlJobLogger.log("计提任务 完成");
            log.info("计提任务 完成");
            return ReturnT.SUCCESS;
            
        } catch (Exception e) {
            log.error("计提任务异常", e);
            XxlJobLogger.log("计提任务异常: {}", e.getMessage());
            return new ReturnT<>(ReturnT.FAIL_CODE, "任务执行失败: " + e.getMessage());
        }
    }
}

