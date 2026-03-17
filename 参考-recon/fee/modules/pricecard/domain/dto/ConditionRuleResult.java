package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;

import java.util.Map;

/**
 * 条件规则解析结果
 */
@Data
public class ConditionRuleResult {
    
    /**
     * 条件参数（JSON格式的Map）
     * 示例：{"operator": "<=", "value": 500}
     */
    private Map<String, Object> params;
    
    /**
     * 条件表达式
     * 示例：boxCount <= 500
     */
    private String expression;
    
    public ConditionRuleResult(Map<String, Object> params, String expression) {
        this.params = params;
        this.expression = expression;
    }
}

