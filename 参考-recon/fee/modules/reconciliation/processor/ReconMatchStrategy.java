package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.MatchStrategyType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.StrategyResult;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 对账匹配策略组件
 * 根据账单属性判断使用哪种匹配策略
 */
@Slf4j
@Component
public class ReconMatchStrategy {
    
    /**
     * 仓租费项名称（用于判断是否为仓租匹配策略）
     */
    @Value("${reconciliation.match.strategy.warehouse-rent-name:仓租}")
    private String warehouseRentName;
    
    /**
     * 判断账单使用的匹配策略
     * 优先级：标准匹配 > 仓租匹配 > 无海外仓SKU匹配
     * 
     * @param bill 账单对象
     * @return 策略判断结果
     */
    public StrategyResult determineStrategy(StorageBillWide bill) {
        if (bill == null) {
            log.warn("账单对象为null，使用默认标准匹配策略");
            return new StrategyResult(MatchStrategyType.STANDARD);
        }
        
        // 标准匹配（默认）：服务商 + 费项(1级,2级,3级) + 对账单号 + 海外仓sku
        // 标准匹配不需要特殊条件，只要有对账单号和海外仓sku即可（默认策略）
        String overseasSku = bill.getOverseasSku();
        
        // 仓租匹配：当bill.getFeeItem(), bill.getFeeType(), bill.getFeeName()都等于配置的仓租名称时
        String feeItem = bill.getFeeItem();
        String feeType = bill.getFeeType();
        String feeName = bill.getFeeName();
        boolean isWarehouseRent = warehouseRentName.equals(feeItem) 
                && warehouseRentName.equals(feeType) 
                && warehouseRentName.equals(feeName);
        
        // 无海外仓SKU匹配：当bill.getOverseasSku()是空值时
        boolean isOverseasSkuBlank = StrUtil.isBlank(overseasSku);
        
        // 按照优先级判断：标准匹配 > 仓租匹配 > 无海外仓SKU匹配
        // 仓租匹配和无海外仓SKU匹配是互斥的，标准匹配是默认策略
        
        // 先判断仓租匹配（仓租场景）
        if (isWarehouseRent) {
            log.debug("账单匹配策略判断 | billId={}, strategy=仓租匹配, reason=仓租场景", bill.getId());
            return new StrategyResult(MatchStrategyType.WAREHOUSE_RENT);
        }
        
        // 再判断无海外仓SKU匹配（海外仓sku为空）
        if (isOverseasSkuBlank) {
            log.debug("账单匹配策略判断 | billId={}, strategy=无海外仓SKU匹配, reason=海外仓SKU为空", bill.getId());
            return new StrategyResult(MatchStrategyType.WITHOUT_OVERSEAS_SKU);
        }
        
        // 默认使用标准匹配
        log.debug("账单匹配策略判断 | billId={}, strategy=标准匹配, reason=默认策略", bill.getId());
        return new StrategyResult(MatchStrategyType.STANDARD);
    }
}
