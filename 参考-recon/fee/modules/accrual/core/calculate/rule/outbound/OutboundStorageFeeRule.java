package org.bsq.tms.fee.modules.accrual.core.calculate.rule.outbound;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.core.calculate.rule.ICalculationRule;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.CalculationResult;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 出库操作费计算规则示例
 * 
 * <p>适用场景：出入库场景
 * <p>计算逻辑：根据仓库价卡计算出库操作费
 * <p>公式：费用 = 数量 * 单价
 * 
 * <p>注意：这是示例规则，实际规则需根据PRD详细实现18条出入库规则
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboundStorageFeeRule implements ICalculationRule {

    @Override
    public String getRuleCode() {
        return "OUTBOUND_STORAGE_FEE";
    }

    @Override
    public String getRuleName() {
        return "出库操作费";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean isApplicable(SourceTypeEnum sourceType, StandardizedRecord record) {
        // 只适用于出入库场景
        if (sourceType != SourceTypeEnum.OUTBOUND) {
            return false;
        }

        // 费用类型必须是出库类型
        if (record.getFeeTypeLevel1() == null) {
            return false;
        }

        // 根据实际业务判断是否适用
        return record.getFeeTypeLevel1().startsWith("OUT_");
    }

    @Override
    public CalculationResult calculate(StandardizedRecord record, AccrualTaskContext context) {
        CalculationResult result = new CalculationResult();
        result.setSourceRecord(record);
        result.setRuleCode(getRuleCode());
        result.setRuleName(getRuleName());

        try {
            // 1. 校验必要参数
            if (record.getQuantity() == null || record.getQuantity() <= 0) {
                result.setSuccess(false);
                result.setFailureReason("出库数量无效");
                result.setIssueType("DATA_INCOMPLETE");
                return result;
            }

            // 2. 调用价卡接口获取单价（这里简化处理，实际需调用外部接口）
            BigDecimal unitPrice = getPriceFromPriceCard(record);
            if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                result.setSuccess(false);
                result.setFailureReason("价卡价格缺失或无效");
                result.setIssueType("PRICE_MISSING");
                return result;
            }

            // 3. 计算费用
            BigDecimal quantity = new BigDecimal(record.getQuantity());
            BigDecimal amount = quantity.multiply(unitPrice)
                    .setScale(10, RoundingMode.HALF_UP);

            // 4. 填充结果
            result.setFeeTypeLevel1("库内费");
            result.setFeeTypeLevel2("出库操作费");
            result.setFeeTypeLevel3("出库费");
            result.setFeeDimension("OUTBOUND_OPERATION_FEE");
            result.setUnitPrice(unitPrice);
            result.setAmount(amount);
            result.setCalcFormula(String.format("出库数量(%s) * 单价(%s) = %s",
                    quantity, unitPrice, amount));
            result.setPriceTableId("PRICE_CARD_001"); // 示例价卡ID
            result.setSuccess(true);

            log.debug("出库操作费计算完成: sourceDetailId={}, amount={}",
                    record.getSourceDetailId(), amount);

        } catch (Exception e) {
            log.error("出库操作费计算失败: sourceDetailId={}",
                    record.getSourceDetailId(), e);
            result.setSuccess(false);
            result.setFailureReason("计算异常: " + e.getMessage());
            result.setIssueType("CALCULATION_ERROR");
        }

        return result;
    }

    /**
     * 从价卡获取单价
     * 
     * <p>TODO: 实际实现需要：
     * <ul>
     *   <li>调用价卡接口</li>
     *   <li>根据仓库、业务类型、订单属性等参数查询</li>
     *   <li>处理价卡缺失、过期等异常情况</li>
     *   <li>实现重试机制</li>
     * </ul>
     *
     * @param record 标准化记录
     * @return 单价
     */
    private BigDecimal getPriceFromPriceCard(StandardizedRecord record) {
        // 示例固定单价，实际需调用价卡接口
        return new BigDecimal("2.50");
    }
}

