package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import lombok.Data;
import org.bsq.tms.fee.common.enums.MatchStrategyType;

/**
 * 对账匹配策略判断结果
 */
@Data
public class StrategyResult {
    /**
     * 策略类型
     */
    private MatchStrategyType strategyType;
    
    /**
     * 是否需要对账单号
     */
    private boolean needReconBillNo;
    
    /**
     * 是否需要海外仓sku
     */
    private boolean needOverseasSku;
    
    public StrategyResult(MatchStrategyType strategyType) {
        this.strategyType = strategyType;
        this.needReconBillNo = strategyType.isNeedReconBillNo();
        this.needOverseasSku = strategyType.isNeedOverseasSku();
    }
}
