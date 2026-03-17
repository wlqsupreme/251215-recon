package org.bsq.tms.fee.modules.accrual.core.guard;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.IssueTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.bsq.tms.fee.modules.accrual.mapper.FeeAccrualQualityIssueMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 质量守卫
 * 负责数据质量校验和异常记录
 * 
 * <p>核心功能：
 * <ul>
 *   <li>6类异常校验规则</li>
 *   <li>异常标记与记录</li>
 *   <li>质量报告生成</li>
 *   <li>告警触发</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QualityGuard {

    private final FeeAccrualQualityIssueMapper qualityIssueMapper;

    /**
     * 校验计算结果质量
     *
     * @param records 计算结果列表
     * @param context 任务上下文
     */
    public void validate(List<StandardizedRecord> records,
                         AccrualTaskContext context) {
        log.info("开始质量校验: taskId={}, resultCount={}",
                context.getTaskId(), records.size());

        int issueCount = 0;

        for (StandardizedRecord record : records) {
            // 1. 检查计算失败记录
            if (record.getSuccess() == null || !record.getSuccess()) {
                // 已经有失败原因和类型，无需额外处理，确保 issueFlag 正确即可
                if (record.getIssueFlag() == null || record.getIssueFlag() == 0) {
                    record.setIssueFlag(1);
                }
                issueCount++;
                continue;
            }

            if (context.getSourceType() == SourceTypeEnum.RENT) {
                continue;
            }

            // 2. 数据完整性校验
            validateDataCompleteness(record, context);
            if (isIssue(record)) {
                issueCount++;
                continue;
            }

            // 3. 价格合理性校验
            validatePriceReasonableness(record, context);
            if (isIssue(record)) {
                issueCount++;
                continue;
            }

            // 4. 尾程费用校验（如适用）
            if (needTailFeeValidation(record)) {
                validateTailFee(record, context);
                if (isIssue(record)) {
                    issueCount++;
                }
            }
        }

        if (issueCount > 0) {
            log.warn("质量校验发现问题: taskId={}, issueCount={}", context.getTaskId(), issueCount);
        } else {
            log.info("质量校验通过: taskId={}", context.getTaskId());
        }
    }

    private boolean isIssue(StandardizedRecord record) {
        return record.getIssueFlag() != null && record.getIssueFlag() == 1;
    }

    /**
     * 标记质量问题
     */
    private void markIssue(StandardizedRecord record, String issueType, String description) {
        record.setSuccess(false); // 标记为不成功
        record.setIssueFlag(1);
        record.setIssueType(issueType);
        record.setFailureReason(description);
    }

    /**
     * 数据完整性校验
     */
    private void validateDataCompleteness(StandardizedRecord record, AccrualTaskContext context) {
        // 检查必填字段
        if (!StringUtils.hasText(record.getWarehouseCode())) {
            markIssue(record, IssueTypeEnum.DATA_INCOMPLETE.getCode(), "仓库代码缺失");
            return;
        }

        // 检查计费必要参数
        if (!StringUtils.hasText(record.getTransportMode())) {
            markIssue(record, IssueTypeEnum.DATA_INCOMPLETE.getCode(), "运输方式缺失");
            return;
        }
    }

    /**
     * 价格合理性校验
     */
    private void validatePriceReasonableness(StandardizedRecord record, AccrualTaskContext context) {
        // 检查单价是否为0或负数
        if (record.getUnitPrice() == null || record.getUnitPrice().signum() <= 0) {
            markIssue(record, IssueTypeEnum.PRICE_MISSING.getCode(), "价卡单价无效或为0");
            return;
        }

        // 检查金额是否异常大（超过阈值）
        if (record.getAmount() != null && record.getAmount().compareTo(new java.math.BigDecimal("10000")) > 0) {
            markIssue(record, "PRICE_ABNORMAL", String.format("费用金额异常：%s（超过10000阈值）", record.getAmount()));
            return;
        }
    }

    /**
     * 判断是否需要尾程费用校验
     */
    private boolean needTailFeeValidation(StandardizedRecord record) {
        // 只有出库场景且有尾程费用时才需要校验
        return record.getFeeTypeLevel1() != null
                && record.getFeeTypeLevel1().contains("尾程");
    }

    /**
     * 尾程费用校验
     */
    private void validateTailFee(StandardizedRecord record, AccrualTaskContext context) {
        // TODO: 实现尾程费用一致性校验
        // 1. 调用易仓尾程接口获取尾程费用
        // 2. 对比IMS计算的尾程费用
        // 3. 如果差异超过阈值，记录异常
    }

    /**
     * 确定严重级别
     */
    private String determineSeverity(String issueType) {
        if (issueType == null) {
            return "MEDIUM";
        }

        switch (issueType) {
            case "DATA_INCOMPLETE":
            case "PRICE_MISSING":
                return "HIGH";
            case "TAIL_EXCEPTION":
            case "ITEM_MISSING":
                return "MEDIUM";
            case "MANUAL_FAILURE":
            case "DUPLICATE_SCOPE":
                return "LOW";
            default:
                return "MEDIUM";
        }
    }
}
