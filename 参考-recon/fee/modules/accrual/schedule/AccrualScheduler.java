package org.bsq.tms.fee.modules.accrual.schedule;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.config.RentCycleConfig;
import org.bsq.tms.fee.modules.accrual.core.lock.LockManager;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualTaskLog;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.TaskStatusEnum;
import org.bsq.tms.fee.modules.accrual.enums.TriggerModeEnum;
import org.bsq.tms.fee.modules.accrual.service.IFeeAccrualTaskLogService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 计提任务调度器
 * 负责任务的创建、拆分和调度
 * 
 * <p>核心功能：
 * <ul>
 *   <li>任务创建与唯一性校验</li>
 *   <li>任务拆分（按仓库、日期等维度）</li>
 *   <li>分布式锁管理</li>
 *   <li>任务状态跟踪</li>
 *   <li>定时任务触发</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccrualScheduler {

    private final LockManager lockManager;
    private final IFeeAccrualTaskLogService taskLogService;
    private final RentCycleConfig rentCycleConfig;
    private final AccrualOrchestrator orchestrator;

    /**
     * 创建并调度计提任务
     *
     * @param sourceType     数据来源类型
     * @param billingDate    计费日期
     * @param warehouseCode  仓库编码（可选）
     * @param triggerMode    触发模式
     * @param operator       操作人（手动触发时）
     * @return 任务ID列表
     */
    public List<String> scheduleTask(SourceTypeEnum sourceType,
                                      LocalDate billingDate,
                                      String warehouseCode,
                                      TriggerModeEnum triggerMode,
                                      String operator,
                                      String businessCodes) {
        log.info("开始创建计提任务: sourceType={}, billingDate={}, warehouse={},businessCodes={}, triggerMode={}",
                sourceType.getCode(), billingDate, warehouseCode,businessCodes, triggerMode.getCode());

        List<String> taskIds = new ArrayList<>();

        try {
            // 1. 构建锁键值
            String lockKey = LockManager.buildTaskLockKey(
                    sourceType.getCode(),
                    billingDate.toString(),
                    warehouseCode,
                    "start"
            );

            // 2. 尝试获取分布式锁
            String lockToken = lockManager.tryLock(lockKey, 300); // 5分钟超时
            if (lockToken == null) {
                log.warn("任务已在执行中，跳过重复创建: lockKey={}", lockKey);
                return taskIds;
            }

            try {
                // 3. 检查是否存在运行中的任务
                if (taskLogService.hasRunningTask(sourceType, triggerMode, billingDate, warehouseCode)) {
                    log.warn("存在运行中的任务，跳过创建: sourceType={}, billingDate={}",
                            sourceType.getCode(), billingDate);
                    return taskIds;
                }

                // 4. 拆分任务（如果未指定仓库，则按仓库拆分）
                List<AccrualTaskContext> taskContexts = splitTasks(
                        sourceType,
                        billingDate,
                        warehouseCode,
                        businessCodes,
                        triggerMode,
                        operator
                );

                // 5. 创建任务日志并发送到消息队列
                for (AccrualTaskContext context : taskContexts) {
                    String taskId = createTaskLog(context);
                    taskIds.add(taskId);

                    // 发送到消息队列（异步执行）
                    orchestrator.dispatchTask(context);
                    
                    log.info("任务创建成功: taskId={}, sourceType={}, billingDate={}, warehouse={}",
                            taskId, context.getSourceType().getCode(),
                            context.getBillingDateStart(), context.getWarehouseCode());
                }

                log.info("批量任务创建完成: 共创建{}个任务", taskIds.size());

            } finally {
                // 6. 释放锁
                lockManager.releaseLock(lockKey, lockToken);
            }

        } catch (Exception e) {
            log.error("创建计提任务失败: sourceType={}, billingDate={}",
                    sourceType.getCode(), billingDate, e);
            throw new RuntimeException("创建计提任务失败: " + e.getMessage(), e);
        }

        return taskIds;
    }

    /**
     * 拆分任务
     * 如果未指定仓库，则按仓库维度拆分；
     * 如果是仓租且配置为周计提，则按周聚合
     *
     * @param sourceType    数据来源类型
     * @param billingDate   计费日期
     * @param warehouseCode 仓库编码
     * @param triggerMode   触发模式
     * @param operator      操作人
     * @return 任务上下文列表
     */
    private List<AccrualTaskContext> splitTasks(SourceTypeEnum sourceType,
                                                 LocalDate billingDate,
                                                 String warehouseCode,
                                                 String businessCodes,
                                                 TriggerModeEnum triggerMode,
                                                 String operator) {
        List<AccrualTaskContext> contexts = new ArrayList<>();

        // 如果指定了仓库，只创建一个任务
        if (warehouseCode != null && !warehouseCode.isEmpty()) {
            AccrualTaskContext context = buildTaskContext(
                    sourceType,
                    billingDate,
                    billingDate,
                    warehouseCode,
                    businessCodes,
                    triggerMode,
                    operator
            );
            contexts.add(context);
            return contexts;
        }

        // TODO: 如果未指定仓库，需要查询所有仓库并按仓库拆分
        // 1. 查询所有活跃仓库列表
        // 2. 对每个仓库创建一个任务上下文
        // 3. 仓租场景需要判断是否按周计提

        // 示例：创建一个默认任务（实际应查询仓库列表）
        AccrualTaskContext defaultContext = buildTaskContext(
                sourceType,
                billingDate,
                billingDate,
                null, // 全仓库任务
                businessCodes,
                triggerMode,
                operator
        );
        contexts.add(defaultContext);
        log.info("任务参数：{}", JSON.toJSONString(defaultContext));
        log.info("任务拆分完成: 共拆分为{}个子任务", contexts.size());
        return contexts;
    }

    /**
     * 构建任务上下文
     *
     * @param sourceType      数据来源类型
     * @param billingDateStart 计费开始日期
     * @param billingDateEnd   计费结束日期
     * @param warehouseCode    仓库编码
     * @param triggerMode      触发模式
     * @param operator         操作人
     * @return 任务上下文
     */
    private AccrualTaskContext buildTaskContext(SourceTypeEnum sourceType,
                                                 LocalDate billingDateStart,
                                                 LocalDate billingDateEnd,
                                                 String warehouseCode,
                                                 String businessCodes,
                                                 TriggerModeEnum triggerMode,
                                                 String operator) {
        AccrualTaskContext context = new AccrualTaskContext();
        context.setTaskId(generateTaskId());
        context.setSourceType(sourceType);
        context.setBillingDateStart(billingDateStart);
        context.setBillingDateEnd(billingDateEnd);
        context.setWarehouseCode(warehouseCode);
        context.setTriggerMode(triggerMode);
        context.setOperator(operator);
        context.setBusinessCodes(businessCodes);
        context.setIsRetry(false);
        context.setStartedAt(LocalDateTime.now());
        context.setTraceId(UUID.randomUUID().toString());

        return context;
    }

    /**
     * 创建任务日志
     *
     * @param context 任务上下文
     * @return 任务ID
     */
    private String createTaskLog(AccrualTaskContext context) {
        FeeAccrualTaskLog taskLog = new FeeAccrualTaskLog();
        taskLog.setTaskId(context.getTaskId());
        taskLog.setTriggerMode(context.getTriggerMode().getCode());
        taskLog.setJobType(context.getSourceType().getCode());
        
        // 构建任务范围JSON
        String scopeJson = buildScopeJson(context);
        taskLog.setScopeJson(scopeJson);
        
        // 构建锁键值
        String lockKey = LockManager.buildTaskLockKey(
                context.getSourceType().getCode(),
                context.getBillingDateStart().toString(),
                context.getWarehouseCode(),
                "start"
        );
        taskLog.setLockKey(lockKey);
        
        taskLog.setStatus(TaskStatusEnum.RUNNING.getCode());
        taskLog.setStartedAt(context.getStartedAt());
        taskLog.setOperator(context.getOperator());

        taskLogService.save(taskLog);
        
        log.info("任务日志创建成功: taskId={}", context.getTaskId());
        return context.getTaskId();
    }

    /**
     * 构建任务范围JSON
     *
     * @param context 任务上下文
     * @return JSON字符串
     */
    private String buildScopeJson(AccrualTaskContext context) {
        // 使用简单的JSON格式
        return String.format(
                "{\"billingDateStart\":\"%s\",\"billingDateEnd\":\"%s\",\"businessCodes\":\"%s\",\"warehouseCode\":\"%s\"}",
                context.getBillingDateStart(),
                context.getBillingDateEnd(),
                context.getBusinessCodes(),
                context.getWarehouseCode() != null ? context.getWarehouseCode() : ""
        );
    }

    /**
     * 生成任务ID
     *
     * @return 任务ID
     */
    public static String generateTaskId() {
        // 格式: ACCRUAL_{yyyyMMdd}_{UUID前8位}
        String date = LocalDate.now().toString().replace("-", "");
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        return String.format("ACCRUAL_%s_%s", date, uuid);
    }

    /**
     * 重跑任务
     *
     * @param originTaskId 原任务ID
     * @param operator     操作人
     * @return 新任务ID
     */
    public String retryTask(String originTaskId, String operator) {
        log.info("开始重跑任务: originTaskId={}, operator={}", originTaskId, operator);

        // 1. 查询原任务日志
        FeeAccrualTaskLog originTask = taskLogService.getByTaskId(originTaskId);
        if (originTask == null) {
            throw new IllegalArgumentException("原任务不存在: " + originTaskId);
        }

        // 2. 解析原任务范围
        // TODO: 从 scopeJson 解析参数
        
        // 3. 创建重跑任务
        AccrualTaskContext context = new AccrualTaskContext();
        context.setTaskId(generateTaskId());
        context.setSourceType(SourceTypeEnum.fromCode(originTask.getJobType()));
        context.setTriggerMode(TriggerModeEnum.RETRY);
        context.setOperator(operator);
        context.setIsRetry(true);
        context.setOriginTaskId(originTaskId);
        context.setStartedAt(LocalDateTime.now());
        context.setTraceId(UUID.randomUUID().toString());

        // 4. 创建任务日志
        String newTaskId = createTaskLog(context);

        // 5. 发送到消息队列
        orchestrator.dispatchTask(context);

        log.info("重跑任务创建成功: originTaskId={}, newTaskId={}", originTaskId, newTaskId);
        return newTaskId;
    }
}

