package org.bsq.tms.fee.modules.accrual.processor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.guard.QualityGuard;
import org.bsq.tms.fee.modules.accrual.core.writer.ResultWriter;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.TaskStatusEnum;
import org.bsq.tms.fee.modules.accrual.processor.rent.RentCalculationEngine;
import org.bsq.tms.fee.modules.accrual.processor.rent.RentDataExtractor;
import org.bsq.tms.fee.modules.accrual.processor.rent.RentDataMapper;
import org.bsq.tms.fee.modules.accrual.service.FeeWaitingAccrualDetailService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 仓租费用计提专门处理器
 * 
 * <p>处理三个仓租场景：
 * <ol>
 *   <li>场景1：自营仓（有item匹配）- 按渠道库存比例分摊</li>
 *   <li>场景2：配件（无item匹配）- 直接使用原仓租费用</li>
 *   <li>场景3：非自营仓（AUSLAX01）- 根据TMS仓租价卡计算</li>
 * </ol>
 * 
 * <p>处理流程：
 * <ol>
 *   <li>数据抽取 - RentDataExtractor</li>
 *   <li>数据映射 - RentDataMapper</li>
 *   <li>费用计算 - RentCalculationEngine</li>
 *   <li>质量校验 - QualityGuard</li>
 *   <li>结果写入 - ResultWriter</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RentAccrualProcessor {

    private final RentDataExtractor rentDataExtractor;
    private final RentDataMapper rentDataMapper;
    private final RentCalculationEngine rentCalculationEngine;
    private final QualityGuard qualityGuard;
    private final ResultWriter resultWriter;
    private final FeeWaitingAccrualDetailService feeWaitingAccrualDetailService;

    /**
     * 处理仓租费用计提任务
     *
     * @param context 任务上下文
     * @return 处理结果统计
     */
    public RentProcessResult processRentAccrual(AccrualTaskContext context) {
        log.info("开始处理仓租费用计提: taskId={}, dateRange={}~{}",
                context.getTaskId(),
                context.getBillingDateStart(),
                context.getBillingDateEnd());

        long startTime = System.currentTimeMillis();
        RentProcessResult processResult = new RentProcessResult();

        try {
            // 1. 数据抽取
            log.info("[{}] 步骤1/5: 仓租数据抽取", context.getTaskId());
            List<Map<String, Object>> rawData = rentDataExtractor.extractRentData(context);
            
            if (rawData.isEmpty()) {
                log.warn("未抽取到仓租数据，任务结束: taskId={}", context.getTaskId());
                processResult.setStatus(TaskStatusEnum.SUCCESS);
                processResult.setRemark("未抽取到仓租数据");
                processResult.setRecordCount(0);
                return processResult;
            }

            // 2. 数据映射转换
            log.info("[{}] 步骤2/5: 仓租数据映射", context.getTaskId());
            List<StandardizedRecord> mappedResults = rentDataMapper.mapToCalculationResults(rawData, context);

            // 3. 费用计算
            log.info("[{}] 步骤3/5: 仓租费用计算", context.getTaskId());
            List<StandardizedRecord> calculationResults = rentCalculationEngine.calculateRentFees(mappedResults, context);

            // 4. 质量校验
            log.info("[{}] 步骤4/5: 质量校验", context.getTaskId());
            qualityGuard.validate(calculationResults, context);
            
            // 统计质量问题
            List<StandardizedRecord> records = calculationResults.stream()
                    .filter(r -> r.getIssueFlag() != null && r.getIssueFlag() == 1)
                    .toList();
            // 写入待计提表
            int issueCount = feeWaitingAccrualDetailService.writeDetailResults(records, context);
            log.info("待处理数据写入完成: taskId={},issueCount={}", context.getTaskId(), issueCount);

            calculationResults = calculationResults.stream()
                    .filter(r -> r.getIssueFlag() == null || r.getIssueFlag() == 0)
                    .toList();

            // 5. 结果写入
            log.info("[{}] 步骤5/5: 结果写入", context.getTaskId());
            int recordCount = resultWriter.writeResults(calculationResults, context);

            // 6. 构建处理结果
            TaskStatusEnum finalStatus = determineFinalStatus(calculationResults);
            String remark = buildProcessRemark(calculationResults, (int)issueCount, recordCount);
            
            processResult.setStatus(finalStatus);
            processResult.setRemark(remark);
            processResult.setRecordCount(recordCount);
            processResult.setQualityIssueCount((int)issueCount);

            long duration = System.currentTimeMillis() - startTime;
            log.info("仓租费用计提处理完成: taskId={}, status={}, recordCount={}, duration={}ms",
                    context.getTaskId(), finalStatus.getCode(), recordCount, duration);

        } catch (Exception e) {
            log.error("仓租费用计提处理失败: taskId={}", context.getTaskId(), e);
            
            String errorMsg = e.getMessage() != null ? e.getMessage() : "未知错误";
            if (errorMsg.length() > 500) {
                errorMsg = errorMsg.substring(0, 500);
            }
            
            processResult.setStatus(TaskStatusEnum.FAILED);
            processResult.setRemark(errorMsg);
            processResult.setRecordCount(0);
        }

        return processResult;
    }

    /**
     * 确定任务最终状态
     */
    private TaskStatusEnum determineFinalStatus(List<StandardizedRecord> results) {
        // 全部失败
        long successCount = results.stream()
                .filter(r -> r.getSuccess() != null && r.getSuccess())
                .count();
        
        long issueCount = results.stream()
                .filter(r -> r.getIssueFlag() != null && r.getIssueFlag() == 1)
                .count();

        if (successCount == 0) {
            return TaskStatusEnum.FAILED;
        }

        // 部分成功（有质量问题）
        if (issueCount > 0) {
            return TaskStatusEnum.PARTIAL;
        }

        // 全部成功
        return TaskStatusEnum.SUCCESS;
    }

    /**
     * 构建处理结果备注
     */
    private String buildProcessRemark(List<StandardizedRecord> results,
                                      int issueCount,
                                      int recordCount) {
        long successCount = results.stream()
                .filter(r -> r.getSuccess() != null && r.getSuccess())
                .count();
        long failedCount = results.size() - successCount;

        return String.format("仓租计提完成: 成功%d条, 失败%d条, 质量问题%d个, 写入记录%d条",
                successCount, failedCount, issueCount, recordCount);
    }

    /**
     * 仓租处理结果
     */
    public static class RentProcessResult {
        private TaskStatusEnum status;
        private String remark;
        private int recordCount;
        private int qualityIssueCount;

        // Getters and Setters
        public TaskStatusEnum getStatus() { return status; }
        public void setStatus(TaskStatusEnum status) { this.status = status; }
        
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
        
        public int getRecordCount() { return recordCount; }
        public void setRecordCount(int recordCount) { this.recordCount = recordCount; }
        
        public int getQualityIssueCount() { return qualityIssueCount; }
        public void setQualityIssueCount(int qualityIssueCount) { this.qualityIssueCount = qualityIssueCount; }
    }
}
