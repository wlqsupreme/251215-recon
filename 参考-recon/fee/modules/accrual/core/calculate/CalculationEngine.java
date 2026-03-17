package org.bsq.tms.fee.modules.accrual.core.calculate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.calculate.rule.ICalculationRule;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.CalculationResult;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 计算引擎
 * 根据业务规则计算费用
 * 
 * <p>核心功能：
 * <ul>
 *   <li>规则匹配与路由</li>
 *   <li>费用计算执行</li>
 *   <li>多费用项分摊</li>
 *   <li>计算结果汇总</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CalculationEngine {

    private final List<ICalculationRule> calculationRules;



    /**
     * 计算费用
     *
     * @param standardizedRecords 标准化记录列表
     * @param context             任务上下文
     * @return 计算结果列表
     */
    public List<CalculationResult> calculate(List<StandardizedRecord> standardizedRecords,
                                              AccrualTaskContext context) {
        log.info("开始费用计算: taskId={}, recordCount={}",
                context.getTaskId(), standardizedRecords.size());

        List<CalculationResult> allResults = new ArrayList<>();

        for (StandardizedRecord record : standardizedRecords) {
            try {
                List<CalculationResult> recordResults = calculateRecord(record, context);
                allResults.addAll(recordResults);
            } catch (Exception e) {
                log.error("费用计算失败: sourceDetailId={}", record.getSourceDetailId(), e);
                // 创建失败记录
                CalculationResult failedResult = createFailedResult(record, e.getMessage());
                allResults.add(failedResult);
            }
        }

        log.info("费用计算完成: taskId={}, resultCount={}", 
                context.getTaskId(), allResults.size());
        return allResults;
    }

    /**
     * 计算单条记录
     *
     * @param record  标准化记录
     * @param context 任务上下文
     * @return 计算结果列表（一条记录可能产生多个费用项）
     */
    private List<CalculationResult> calculateRecord(StandardizedRecord record,
                                                     AccrualTaskContext context) {
        List<CalculationResult> results = new ArrayList<>();

        // 根据来源类型选择适用的规则
        SourceTypeEnum sourceType = context.getSourceType();
        
        for (ICalculationRule rule : calculationRules) {
            // 检查规则是否适用于当前场景和记录
            if (!rule.isApplicable(sourceType, record)) {
                continue;
            }

            try {
                // 执行规则计算
                CalculationResult result = rule.calculate(record, context);
                if (result != null && result.getSuccess()) {
                    results.add(result);
                    log.debug("规则匹配成功: ruleCode={}, feeDimension={}, amount={}",
                            result.getRuleCode(),
                            result.getFeeDimension(),
                            result.getAmount());
                }
            } catch (Exception e) {
                log.error("规则执行失败: ruleCode={}, sourceDetailId={}",
                        rule.getRuleCode(), record.getSourceDetailId(), e);
                // 继续执行其他规则
            }
        }

        // 如果没有任何规则匹配，标记为规则缺失异常
        if (results.isEmpty()) {
            log.warn("未找到匹配的计算规则: sourceType={}, feeTypeLevel1={}, feeTypeLevel2={}",
                    sourceType, record.getFeeTypeLevel1(), record.getFeeTypeLevel2());
            
            CalculationResult noRuleResult = new CalculationResult();
            noRuleResult.setSourceRecord(record);
            noRuleResult.setSuccess(false);
            noRuleResult.setFailureReason("未找到匹配的计算规则");
            noRuleResult.setIssueType("RULE_NOT_FOUND");
            results.add(noRuleResult);
        }

        return results;
    }

    /**
     * 创建失败结果
     *
     * @param record  标准化记录
     * @param message 失败原因
     * @return 失败的计算结果
     */
    private CalculationResult createFailedResult(StandardizedRecord record, String message) {
        CalculationResult result = new CalculationResult();
        result.setSourceRecord(record);
        result.setSuccess(false);
        result.setFailureReason(message);
        result.setIssueType("CALCULATION_ERROR");
        return result;
    }
}

