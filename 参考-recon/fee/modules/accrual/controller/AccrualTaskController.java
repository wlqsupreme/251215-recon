package org.bsq.tms.fee.modules.accrual.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;
import org.bsq.tms.fee.modules.accrual.schedule.AccrualScheduler;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 计提任务控制器
 * 提供任务创建、重跑等接口
 */
@Slf4j
@RestController
@RequestMapping("/accrual/task")
@Tag(name = "计提任务管理", description = "计提任务的创建、查询、重跑等操作")
@RequiredArgsConstructor
public class AccrualTaskController {

    private final AccrualScheduler accrualScheduler;

    /**
     * 手动触发计提任务
     */
    @PostMapping("/trigger")
    @Operation(summary = "手动触发计提", description = "手动触发指定日期和类型的计提任务")
    public Result<List<String>> triggerTask(
            @Parameter(description = "数据来源类型", required = true)
            @RequestParam String sourceType,
            
            @Parameter(description = "计费日期-开始 (yyyy-MM-dd)", required = true)
            @RequestParam String billingDateStart,

            @Parameter(description = "计费日期-开始 (yyyy-MM-dd)", required = true)
            @RequestParam String billingDateEnd,
            
            @Parameter(description = "仓库编码（可选）")
            @RequestParam(required = false) String warehouseCode,

            @Parameter(description = "业务单号（可选）")
            @RequestParam(required = false) String businessCodes,
            
            @Parameter(description = "操作人", required = true)
            @RequestParam String operator) {
        
        log.info("手动触发计提任务: sourceType={}, billingDate={}, warehouse={},businessCodes={}, operator={}",
                sourceType, billingDateStart, warehouseCode,businessCodes, operator);

        try {
            SourceTypeEnum sourceTypeEnum = SourceTypeEnum.fromCode(sourceType);
            LocalDate date = LocalDate.parse(billingDateStart);
            LocalDate end = LocalDate.parse(billingDateEnd);
            List<LocalDate> localDates = getLocalDates(date, end);
            List<String> taskIds = new ArrayList<>();
            if (StringUtils.isNotBlank(businessCodes)) {
                LocalDate currentDate = LocalDate.now();
                taskIds.addAll(accrualScheduler.scheduleTask(
                        sourceTypeEnum,
                        currentDate,
                        warehouseCode,
                        TriggerModeEnum.MANUAL,
                        operator,
                        businessCodes
                ));;
            } else {
                localDates.forEach(localDate -> taskIds.addAll(accrualScheduler.scheduleTask(
                        sourceTypeEnum,
                        localDate,
                        warehouseCode,
                        TriggerModeEnum.MANUAL,
                        operator,
                        null
                )));
            }
            return Result.OK("计提任务创建成功", taskIds);

        } catch (IllegalArgumentException e) {
            log.error("参数错误: {}", e.getMessage());
            return Result.error("参数错误: " + e.getMessage());
        } catch (Exception e) {
            log.error("触发计提任务失败", e);
            return Result.error("触发计提任务失败: " + e.getMessage());
        }
    }

    /**
     * 获取起止日期间所有日期
     *
     * @param beginDate 起始日期
     * @param endDate   结束日期
     * @return 日期列表
     */
    public static List<LocalDate> getLocalDates(LocalDate beginDate, LocalDate endDate) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate date = beginDate;
        while (!date.isAfter(endDate)) {
            dates.add(date);
            date = date.plusDays(1);
        }
        return dates;
    }

    /**
     * 重跑计提任务
     */
    @PostMapping("/retry")
    @Operation(summary = "重跑计提任务", description = "重新执行已完成或失败的计提任务")
    public Result<String> retryTask(
            @Parameter(description = "原任务ID", required = true)
            @RequestParam String originTaskId,
            
            @Parameter(description = "操作人", required = true)
            @RequestParam String operator) {
        
        log.info("重跑计提任务: originTaskId={}, operator={}", originTaskId, operator);

        try {
            String newTaskId = accrualScheduler.retryTask(originTaskId, operator);
            return Result.OK("重跑任务创建成功", newTaskId);

        } catch (IllegalArgumentException e) {
            log.error("参数错误: {}", e.getMessage());
            return Result.error("参数错误: " + e.getMessage());
        } catch (Exception e) {
            log.error("重跑计提任务失败", e);
            return Result.error("重跑计提任务失败: " + e.getMessage());
        }
    }

    /**
     * 手动触发补偿计提任务
     */
    @PostMapping("/manual-trigger")
    @Operation(summary = "手动触发补偿计提", description = "用于定时任务失败后的补偿或历史数据补跑")
    public Result<String> manualTrigger(
            @Parameter(description = "数据来源类型", required = true)
            @RequestParam String sourceType,
            
            @Parameter(description = "计费日期，格式：yyyy-MM-dd", required = true)
            @RequestParam String billingDate,
            
            @Parameter(description = "仓库代码（可选）")
            @RequestParam(required = false) String warehouseCode,

            @Parameter(description = "业务单号（可选）")
            @RequestParam(required = false) String businessCodes,
            
            @Parameter(description = "操作人", required = true)
            @RequestParam String operator) {
        
        log.info("手动触发计提任务: sourceType={}, billingDate={}, warehouseCode={}, operator={}",
                sourceType, billingDate, warehouseCode, operator);

        try {
            SourceTypeEnum sourceTypeEnum = SourceTypeEnum.fromCode(sourceType);
            LocalDate date = LocalDate.parse(billingDate);
            
            accrualScheduler.scheduleTask(
                    sourceTypeEnum, 
                    date, 
                    warehouseCode, 
                    TriggerModeEnum.MANUAL, 
                    operator,
                    businessCodes
            );
            
            return Result.OK("手动计提任务已提交");
        } catch (Exception e) {
            log.error("手动触发计提任务失败", e);
            return Result.error("手动触发失败: " + e.getMessage());
        }
    }
}

