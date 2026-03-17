package org.bsq.tms.fee.modules.accrual.config;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 仓租计提周期配置（代码化配置，替代数据库表）
 * 维护服务商、仓库的计提周期（日计提/周计提）
 *
 * @author tms
 * @since 2025-11-25
 */
@Component
public class RentCycleConfig {

    /**
     * 计提周期类型
     */
    @Getter
    @AllArgsConstructor
    public enum CycleType {
        DAY("DAY", "日计提"),
        WEEK("WEEK", "周计提");

        private final String code;
        private final String name;
    }

    /**
     * 周期配置规则
     */
    @Getter
    @AllArgsConstructor
    public static class CycleRule {
        private String providerCode;    // 服务商编码
        private String warehouseCode;   // 仓库编码（可为null表示该服务商下所有仓库）
        private CycleType cycleType;    // 计提周期类型
        private String remark;          // 备注
    }

    /**
     * 仓租计提周期配置（服务商+仓库 → 周期类型）
     * Key: providerCode-warehouseCode（warehouseCode为*表示该服务商下所有仓库）
     */
    private static final Map<String, CycleRule> RENT_CYCLE_CONFIG = new HashMap<>();

    static {
        // ============== 周计提配置（示例：恒健美国仓按周计提）==============
        RENT_CYCLE_CONFIG.put("HJ_US-*", new CycleRule(
                "HJ_US", "*", CycleType.WEEK,
                "恒健美国仓按周计提，其余按日"
        ));

        RENT_CYCLE_CONFIG.put("HJ_US-US-HJ-01", new CycleRule(
                "HJ_US", "US-HJ-01", CycleType.WEEK,
                "恒健美国仓01按周计提"
        ));

        // ============== 日计提配置（默认）==============
        // 大部分服务商按日计提，默认策略为DAY
        RENT_CYCLE_CONFIG.put("DEW_CN-*", new CycleRule(
                "DEW_CN", "*", CycleType.DAY,
                "德威中国仓按日计提"
        ));

        // 可以继续添加其他服务商配置...
    }

    /**
     * 获取服务商+仓库的计提周期
     * 优先级：精确匹配（providerCode-warehouseCode）> 服务商匹配（providerCode-*）> 默认（DAY）
     *
     * @param providerCode 服务商编码
     * @param warehouseCode 仓库编码
     * @return 计提周期类型
     */
    public static CycleType getCycleType(String providerCode, String warehouseCode) {
        if (providerCode == null) {
            return CycleType.DAY; // 默认日计提
        }

        // 1. 精确匹配：providerCode-warehouseCode
        String exactKey = providerCode + "-" + (warehouseCode != null ? warehouseCode : "");
        CycleRule exactRule = RENT_CYCLE_CONFIG.get(exactKey);
        if (exactRule != null) {
            return exactRule.getCycleType();
        }

        // 2. 服务商匹配：providerCode-*
        String providerKey = providerCode + "-*";
        CycleRule providerRule = RENT_CYCLE_CONFIG.get(providerKey);
        if (providerRule != null) {
            return providerRule.getCycleType();
        }

        // 3. 默认日计提
        return CycleType.DAY;
    }

    /**
     * 判断是否为周计提
     *
     * @param providerCode 服务商编码
     * @param warehouseCode 仓库编码
     * @return true-周计提，false-日计提
     */
    public static boolean isWeeklyCycle(String providerCode, String warehouseCode) {
        return CycleType.WEEK == getCycleType(providerCode, warehouseCode);
    }

    /**
     * 判断是否为日计提
     *
     * @param providerCode 服务商编码
     * @param warehouseCode 仓库编码
     * @return true-日计提，false-周计提
     */
    public static boolean isDailyCycle(String providerCode, String warehouseCode) {
        return CycleType.DAY == getCycleType(providerCode, warehouseCode);
    }

    /**
     * 添加新的周期配置（运行时动态添加，可选功能）
     *
     * @param providerCode 服务商编码
     * @param warehouseCode 仓库编码（null或*表示该服务商下所有仓库）
     * @param cycleType 计提周期类型
     * @param remark 备注
     */
    public static void addCycleConfig(String providerCode, String warehouseCode, 
                                      CycleType cycleType, String remark) {
        String key = providerCode + "-" + (warehouseCode != null ? warehouseCode : "*");
        RENT_CYCLE_CONFIG.put(key, new CycleRule(providerCode, warehouseCode, cycleType, remark));
    }

    /**
     * 获取所有配置（用于运营查看）
     *
     * @return 配置Map
     */
    public static Map<String, CycleRule> getAllConfig() {
        return new HashMap<>(RENT_CYCLE_CONFIG);
    }
}

