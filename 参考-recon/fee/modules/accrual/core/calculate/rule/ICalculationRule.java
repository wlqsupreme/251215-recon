package org.bsq.tms.fee.modules.accrual.core.calculate.rule;

import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualTaskContext;
import org.bsq.tms.fee.modules.accrual.domain.dto.CalculationResult;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.SourceTypeEnum;

/**
 * 计算规则接口
 * 所有费用计算规则必须实现此接口
 */
public interface ICalculationRule {

    /**
     * 规则编码（唯一标识）
     *
     * @return 规则编码
     */
    String getRuleCode();

    /**
     * 规则名称
     *
     * @return 规则名称
     */
    String getRuleName();

    /**
     * 规则优先级（数字越小优先级越高）
     *
     * @return 优先级
     */
    int getPriority();

    /**
     * 判断规则是否适用
     *
     * @param sourceType 数据来源类型
     * @param record     标准化记录
     * @return 是否适用
     */
    boolean isApplicable(SourceTypeEnum sourceType, StandardizedRecord record);

    /**
     * 执行规则计算
     *
     * @param record  标准化记录
     * @param context 任务上下文
     * @return 计算结果
     */
    CalculationResult calculate(StandardizedRecord record, AccrualTaskContext context);
}

