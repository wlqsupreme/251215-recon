package org.bsq.tms.fee.modules.accrual.core.calculate.rule.rent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.enums.RentCycleTypeEnum;
import org.bsq.tms.fee.modules.accrual.config.RentCycleConfig;
import org.bsq.tms.fee.modules.accrual.core.calculate.rule.ICalculationRule;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.CalculationResult;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 仓租费计算规则示例（按日计提）
 * 
 * <p>适用场景：仓租场景
 * <p>计算逻辑：根据库龄段和体积计算仓租费
 * <p>公式：费用 = 体积(m³) * 单价 * 天数
 * 
 * <p>注意：这是示例规则，实际规则需根据PRD详细实现4类仓租规则
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailyRentFeeRule implements ICalculationRule {

    private final RentCycleConfig rentCycleConfig;

    @Override
    public String getRuleCode() {
        return "RENT_DAILY_FEE";
    }

    @Override
    public String getRuleName() {
        return "仓租费（按日）";
    }

    @Override
    public int getPriority() {
        return 200;
    }

    @Override
    public boolean isApplicable(SourceTypeEnum sourceType, StandardizedRecord record) {
        // 只适用于仓租场景
        if (sourceType != SourceTypeEnum.RENT) {
            return false;
        }

        // 检查是否按日计提
        RentCycleConfig.CycleType cycleType = rentCycleConfig.getCycleType(
                record.getServiceProvider(),
                record.getWarehouseCode()
        );

        return RentCycleTypeEnum.DAY.getCode().equals(cycleType);
    }

    @Override
    public CalculationResult calculate(StandardizedRecord record, AccrualTaskContext context) {
        CalculationResult result = new CalculationResult();
        result.setSourceRecord(record);
        result.setRuleCode(getRuleCode());
        result.setRuleName(getRuleName());

        try {
            // 1. 校验必要参数
            if (record.getVolumeCbm() == null || record.getVolumeCbm().compareTo(BigDecimal.ZERO) <= 0) {
                result.setSuccess(false);
                result.setFailureReason("体积缺失或无效");
                result.setIssueType("DATA_INCOMPLETE");
                return result;
            }

            if (record.getRentAge() == null || record.getRentAge() <= 0) {
                result.setSuccess(false);
                result.setFailureReason("库龄缺失或无效");
                result.setIssueType("DATA_INCOMPLETE");
                return result;
            }

            // 2. 根据库龄段获取单价（调用价卡接口）
            BigDecimal unitPrice = getPriceByRentAge(record);
            if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                result.setSuccess(false);
                result.setFailureReason("价卡价格缺失或无效");
                result.setIssueType("PRICE_MISSING");
                return result;
            }

            // 3. 计算费用（体积 * 单价 * 1天）
            BigDecimal amount = record.getVolumeCbm()
                    .multiply(unitPrice)
                    .multiply(BigDecimal.ONE) // 按日计提，天数为1
                    .setScale(10, RoundingMode.HALF_UP);

            // 4. 填充结果
            result.setFeeDimension("RENT_DAILY_STORAGE");
            result.setUnitPrice(unitPrice);
            result.setAmount(amount);
            result.setCalcFormula(String.format("体积(%s m³) * 单价(%s) * 天数(1) = %s",
                    record.getVolumeCbm(), unitPrice, amount));
            result.setPriceTableId("RENT_PRICE_CARD_001");
            result.setSuccess(true);

            log.debug("仓租费计算完成: sourceDetailId={}, amount={}",
                    record.getSourceDetailId(), amount);

        } catch (Exception e) {
            log.error("仓租费计算失败: sourceDetailId={}",
                    record.getSourceDetailId(), e);
            result.setSuccess(false);
            result.setFailureReason("计算异常: " + e.getMessage());
            result.setIssueType("CALCULATION_ERROR");
        }

        return result;
    }

    /**
     * 根据库龄段获取单价
     * 
     * <p>TODO: 实际实现需要：
     * <ul>
     *   <li>根据库龄段（0-30天、31-60天、61-90天、90天以上）匹配不同单价</li>
     *   <li>调用仓租价卡接口</li>
     *   <li>处理价卡缺失情况</li>
     * </ul>
     *
     * @param record 标准化记录
     * @return 单价
     */
    private BigDecimal getPriceByRentAge(StandardizedRecord record) {
        // 示例：根据库龄返回不同单价
        int rentAge = record.getRentAge();
        if (rentAge <= 30) {
            return new BigDecimal("0.15"); // 0-30天单价
        } else if (rentAge <= 60) {
            return new BigDecimal("0.18"); // 31-60天单价
        } else if (rentAge <= 90) {
            return new BigDecimal("0.22"); // 61-90天单价
        } else {
            return new BigDecimal("0.25"); // 90天以上单价
        }
    }
}

