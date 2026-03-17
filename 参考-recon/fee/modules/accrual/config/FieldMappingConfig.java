package org.bsq.tms.fee.modules.accrual.config;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 字段映射配置（代码化配置，替代数据库表）
 * 统一三端字段映射：OUTBOUND（出入库）/ RENT（仓租）/ MANUAL（补录）
 *
 * @author tms
 * @since 2025-11-25
 */
@Component
public class FieldMappingConfig {

    /**
     * 场景枚举
     */
    @Getter
    @AllArgsConstructor
    public enum Scene {
        OUTBOUND("OUTBOUND", "出入库"),
        RENT("RENT", "仓租"),
        MANUAL("MANUAL", "补录");

        private final String code;
        private final String name;
    }

    /**
     * 兜底策略枚举
     */
    @Getter
    @AllArgsConstructor
    public enum FallbackStrategy {
        RAISE("RAISE", "抛出异常"),
        DEFAULT("DEFAULT", "使用默认值"),
        MARK_ISSUE("MARK_ISSUE", "标记异常但继续");

        private final String code;
        private final String name;
    }

    /**
     * 字段映射规则
     */
    @Getter
    @AllArgsConstructor
    public static class MappingRule {
        private String targetField;           // 目标字段名
        private String sourceTable;           // 来源表名
        private String sourceField;           // 来源字段名
        private String transformRule;         // 转换规则（如维表映射说明）
        private FallbackStrategy fallbackStrategy; // 兜底策略
        private String defaultValue;          // 默认值
        private String issueCode;             // 异常码
        private boolean displayFlag;          // 是否展示到前端
        private String remark;                // 备注
    }

    // ============== 出入库场景字段映射 ==============
    private static final Map<String, MappingRule> OUTBOUND_MAPPING = new HashMap<>();

    static {
        // 计费时间
        OUTBOUND_MAPPING.put("billing_date", new MappingRule(
                "billing_date", "warehouse_order", "billing_date",
                null, FallbackStrategy.RAISE, null, null, true,
                "计费时间，必填"
        ));

        // 付款公司
        OUTBOUND_MAPPING.put("pay_company", new MappingRule(
                "pay_company", "base_bestqi_supplier_company", "name",
                "维表映射", FallbackStrategy.MARK_ISSUE, null, "DATA_INCOMPLETE", true,
                "费用归属主体，缺失需补齐维表"
        ));

        // 仓库名称
        OUTBOUND_MAPPING.put("warehouse_name", new MappingRule(
                "warehouse_name", "warehouse_order", "name",
                null, FallbackStrategy.DEFAULT, "", null, true,
                "多语言仓库名称"
        ));

        // 渠道
        OUTBOUND_MAPPING.put("channel", new MappingRule(
                "channel", "warehouse_order", "channel_code",
                null, FallbackStrategy.DEFAULT, "UNKNOWN", "DATA_INCOMPLETE", true,
                "分摊维度，渠道比例拆分"
        ));

        // 运输方式
        OUTBOUND_MAPPING.put("transport_mode", new MappingRule(
                "transport_mode", "warehouse_order", "shipping_method",
                "base_transport_mode.self_delivery", FallbackStrategy.DEFAULT, null, null, true,
                "判断是否自提、尾程路由"
        ));

    }

    // ============== 仓租场景字段映射 ==============
    private static final Map<String, MappingRule> RENT_MAPPING = new HashMap<>();

    static {
        // 计费时间
        RENT_MAPPING.put("billing_date", new MappingRule(
                "billing_date", "inventory_age_daily_report", "biz_date",
                null, FallbackStrategy.RAISE, null, null, true,
                "计费时间，必填"
        ));

        // 仓库代码
        RENT_MAPPING.put("warehouse_code", new MappingRule(
                "warehouse_code", "inventory_age_daily_report", "warehouse_code",
                null, FallbackStrategy.RAISE, null, null, true,
                "计提仓库主键"
        ));

        // 渠道
        RENT_MAPPING.put("channel", new MappingRule(
                "channel", "inventory_age_daily_report", "channel_name",
                null, FallbackStrategy.RAISE, null, null, true,
                "渠道映射，按渠道比例拆分"
        ));

        // 服务商
        RENT_MAPPING.put("service_provider", new MappingRule(
                "service_provider", "storage_bill_rent_wide", "provider",
                null, FallbackStrategy.DEFAULT, "UNKNOWN", null, true,
                "费用开票服务商"
        ));

        // 业务单号（租金批次）
        RENT_MAPPING.put("biz_doc_no", new MappingRule(
                "biz_doc_no", "storage_bill_rent_wide", "bill_no",
                null, FallbackStrategy.RAISE, null, null, true,
                "租金批次，用于重跑定位"
        ));

        // 海外仓SKU
        RENT_MAPPING.put("overseas_sku", new MappingRule(
                "overseas_sku", "storage_bill_rent_wide", "overseas_sku",
                null, FallbackStrategy.DEFAULT, null, null, true,
                "渠道分摊与ITEM映射依据"
        ));

        // ITEM代码
        RENT_MAPPING.put("item_code", new MappingRule(
                "item_code", "base_oversea_sku_mapping", "item",
                "海外仓映射sku→item", FallbackStrategy.MARK_ISSUE, null, "ITEM_MISSING", true,
                "ITEM未匹配时转配件并打标"
        ));

        // 计提数量（渠道库存）
        RENT_MAPPING.put("quantity", new MappingRule(
                "quantity", "inventory_age_daily_report", "channel_qty",
                null, FallbackStrategy.DEFAULT, "0", null, true,
                "仓租渠道库存"
        ));

        // 订单数量（总库存）
        RENT_MAPPING.put("order_quantity", new MappingRule(
                "order_quantity", "inventory_age_daily_report", "total_qty",
                null, FallbackStrategy.DEFAULT, "0", null, true,
                "总库存，用于比例校验"
        ));

        // 库龄
        RENT_MAPPING.put("rent_age", new MappingRule(
                "rent_age", "inventory_age_daily_report", "inventory_age",
                null, FallbackStrategy.DEFAULT, "0", null, true,
                "仓租库龄原值"
        ));

        // 库龄段
        RENT_MAPPING.put("rent_age_bucket", new MappingRule(
                "rent_age_bucket", "age_bucket_mapping", "age_bucket",
                "库龄段映射", FallbackStrategy.DEFAULT, "0-30", null, true,
                "仓租库龄段，用于价卡选择"
        ));

        // 体积
        RENT_MAPPING.put("volume_cbm", new MappingRule(
                "volume_cbm", "inventory_age_daily_report", "volume",
                null, FallbackStrategy.MARK_ISSUE, null, "DATA_INCOMPLETE", true,
                "体积信息"
        ));

        // 重量
        RENT_MAPPING.put("weight_kg", new MappingRule(
                "weight_kg", "inventory_age_daily_report", "weight",
                null, FallbackStrategy.MARK_ISSUE, null, "DATA_INCOMPLETE", true,
                "重量信息"
        ));

        // 分区
        RENT_MAPPING.put("zone_code", new MappingRule(
                "zone_code", "inventory_age_daily_report", "zone",
                null, FallbackStrategy.DEFAULT, null, null, true,
                "仓内分区，用于运营分析"
        ));
    }

    // ============== 补录场景字段映射 ==============
    private static final Map<String, MappingRule> MANUAL_MAPPING = new HashMap<>();

    static {
        // 计费时间
        MANUAL_MAPPING.put("billing_date", new MappingRule(
                "billing_date", "fee_accrual_manual_entry", "billing_date",
                null, FallbackStrategy.RAISE, null, null, true,
                "计费时间，必填"
        ));

        // 仓库代码
        MANUAL_MAPPING.put("warehouse_code", new MappingRule(
                "warehouse_code", "fee_accrual_manual_entry", "warehouse_code",
                null, FallbackStrategy.RAISE, null, null, true,
                "计提仓库主键"
        ));

        // 渠道
        MANUAL_MAPPING.put("channel", new MappingRule(
                "channel", "fee_accrual_manual_entry", "channel",
                "upper(?)", FallbackStrategy.DEFAULT, "MANUAL", null, true,
                "用户录入为空时默认"
        ));

        // 服务商
        MANUAL_MAPPING.put("service_provider", new MappingRule(
                "service_provider", "fee_accrual_manual_entry", "provider",
                null, FallbackStrategy.DEFAULT, "UNKNOWN", null, true,
                "费用开票服务商"
        ));

        // 运输方式
        MANUAL_MAPPING.put("transport_mode", new MappingRule(
                "transport_mode", "fee_accrual_manual_entry", "transport_mode",
                null, FallbackStrategy.DEFAULT, null, null, true,
                "运输方式"
        ));

        // 承运商
        MANUAL_MAPPING.put("carrier", new MappingRule(
                "carrier", "fee_accrual_manual_entry", "carrier",
                null, FallbackStrategy.DEFAULT, null, null, true,
                "承运商"
        ));


    }

    /**
     * 根据场景获取字段映射配置
     *
     * @param scene 场景
     * @return 字段映射配置Map
     */
    public static Map<String, MappingRule> getMappingByScene(Scene scene) {
        switch (scene) {
            case OUTBOUND:
                return OUTBOUND_MAPPING;
            case RENT:
                return RENT_MAPPING;
            case MANUAL:
                return MANUAL_MAPPING;
            default:
                throw new IllegalArgumentException("不支持的场景: " + scene);
        }
    }

    /**
     * 获取指定场景的字段映射规则
     *
     * @param scene 场景
     * @param targetField 目标字段
     * @return 映射规则
     */
    public static MappingRule getMappingRule(Scene scene, String targetField) {
        Map<String, MappingRule> mapping = getMappingByScene(scene);
        return mapping.get(targetField);
    }

    /**
     * 根据场景代码获取字段映射配置（用于DataNormalizer）
     * 
     * @param sceneCode 场景代码（OUTBOUND/RENT/MANUAL）
     * @return 字段映射配置Map（key=目标字段名，value=源字段表达式）
     */
    public Map<String, String> getMappingForScene(String sceneCode) {
        Scene scene;
        try {
            scene = Scene.valueOf(sceneCode);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("不支持的场景代码: " + sceneCode);
        }

        Map<String, MappingRule> mappingRules = getMappingByScene(scene);
        Map<String, String> result = new HashMap<>();

        // 将MappingRule转换为简单的字段映射表达式
        for (Map.Entry<String, MappingRule> entry : mappingRules.entrySet()) {
            String targetField = entry.getKey();
            MappingRule rule = entry.getValue();
            
            // 构建源字段表达式：table.field
            String sourceExpression = rule.getSourceTable() + "." + rule.getSourceField();
            result.put(targetField, sourceExpression);
        }

        return result;
    }
}

