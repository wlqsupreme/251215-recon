package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 对账匹配策略类型枚举
 */
@Getter
public enum MatchStrategyType {
    /**
     * 标准匹配（默认）：服务商 + 费项(1级,2级,3级) + 对账单号 + 海外仓sku
     */
    STANDARD("标准匹配", true, true),
    
    /**
     * 仓租匹配：当bill.getFeeItem(), bill.getFeeType(), bill.getFeeName()都等于"仓租"时
     * 匹配规则：服务商 + 费项(1级,2级,3级) + 海外仓sku（不需要对账单号）
     */
    WAREHOUSE_RENT("仓租匹配", false, true),
    
    /**
     * 无海外仓SKU匹配：当bill.getOverseasSku()是空值时
     * 匹配规则：服务商 + 费项(1级,2级,3级) + 对账单号（不需要海外仓sku）
     */
    WITHOUT_OVERSEAS_SKU("无海外仓SKU匹配", true, false);
    
    private final String description;
    private final boolean needReconBillNo;  // 是否需要对账单号
    private final boolean needOverseasSku;  // 是否需要海外仓sku
    
    MatchStrategyType(String description, boolean needReconBillNo, boolean needOverseasSku) {
        this.description = description;
        this.needReconBillNo = needReconBillNo;
        this.needOverseasSku = needOverseasSku;
    }
}
