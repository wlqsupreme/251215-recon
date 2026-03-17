package org.bsq.tms.fee.common.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 仓租/账单导入相关枚举
 */
public final class StorageBillImportEnums {

    private StorageBillImportEnums() {
    }

    /**
     * 导入类型：账单/仓租
     */
    @Getter
    @AllArgsConstructor
    public enum Type {
        BILL("BILL", "账单"),
        RENT("RENT", "仓租"),
        RECON_BILL_NO("RECON_BILL_NO", "对账单号配置"),
        RECON_DIFF_THRESHOLD("RECON_DIFF_THRESHOLD", "对账差异阈值配置");

        private final String code;
        private final String description;

        @JsonValue
        public String getCode() {
            return code;
        }

        @JsonCreator
        public static Type fromCode(String code) {
            if (code == null) {
                return null;
            }
            String normalized = code.trim();
            if (normalized.isEmpty()) {
                return null;
            }
            normalized = normalized.toUpperCase(Locale.ROOT);
            String finalNormalized = normalized;
            return Arrays.stream(values())
                    .filter(item -> Objects.equals(item.code, finalNormalized))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("不支持的导入类型: " + code));
        }

        public boolean isBill() {
            return this == BILL;
        }

        public boolean isRent() {
            return this == RENT;
        }
    }

    /**
     * 导入记录状态
     */
    @Getter
    @AllArgsConstructor
    public enum Status {
        VALID("VALID", "有效"),
        INVALID("INVALID", "无效"),
        DELETED("DELETED", "已删除");

        private final String code;
        private final String description;

        @JsonValue
        public String getCode() {
            return code;
        }

        @JsonCreator
        public static Status fromCode(String code) {
            if (code == null) {
                return null;
            }
            String normalized = code.trim().toUpperCase(Locale.ROOT);
            if (normalized.isEmpty()) {
                return null;
            }
            return Arrays.stream(values())
                    .filter(item -> Objects.equals(item.code, normalized))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("不支持的导入状态: " + code));
        }

        public boolean isDeleted() {
            return this == DELETED;
        }
    }

    /**
     * 导入处理状态
     */
    @Getter
    @AllArgsConstructor
    public enum ProcessStatus {
        PENDING("PENDING", "待处理"),
        PROCESSING("PROCESSING", "处理中"),
        SUCCESS("SUCCESS", "处理成功"),
        FAILED("FAILED", "处理失败");

        private final String code;
        private final String description;

        @JsonValue
        public String getCode() {
            return code;
        }

        @JsonCreator
        public static ProcessStatus fromCode(String code) {
            if (code == null) {
                return null;
            }
            String normalized = code.trim().toUpperCase(Locale.ROOT);
            if (normalized.isEmpty()) {
                return null;
            }
            return Arrays.stream(values())
                    .filter(item -> Objects.equals(item.code, normalized))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("不支持的处理状态: " + code));
        }

        public boolean completed() {
            return this == SUCCESS || this == FAILED;
        }
    }

    /**
     * 映射方式
     */
    @Getter
    @AllArgsConstructor
    public enum MappingMode {
        MAPPING("MAPPING", "映射", false),
        FIXED("FIXED", "固定值", true),
        ROW_TO_COLUMN("ROW_TO_COLUMN", "列转行", true),
        SPLIT("SPLIT", "分拆", true);

        private final String code;
        private final String description;
        private final boolean requireContent;

        @JsonValue
        public String getCode() {
            return code;
        }

        public boolean requiresContent() {
            return requireContent;
        }

        @JsonCreator
        public static MappingMode fromCode(String code) {
            if (code == null) {
                return null;
            }
            String normalized = code.trim();
            if (normalized.isEmpty()) {
                return null;
            }
            normalized = normalized.toUpperCase(Locale.ROOT);
            String finalNormalized = normalized;
            return Arrays.stream(values())
                    .filter(item -> Objects.equals(item.code, finalNormalized))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("不支持的映射方式: " + code));
        }
    }

    /**
     * 账单配置费用规则
     */
    @Getter
    @AllArgsConstructor
    public enum ExcelCostRule {
        SKU_COST_SPLIT("sku_cost_split", "费用按SKU分摊"),
        AMOUNT_UNPIVOT("amount_unpivot", "金额列转行"),
        COST_UNPIVOT("cost_unpivot", "费用列转行");

        private final String code;
        private final String description;

        @JsonValue
        public String getCode() {
            return code;
        }

        @JsonCreator
        public static ExcelCostRule fromCode(String code) {
            if (code == null) {
                return null;
            }
            String normalized = code.trim();
            if (normalized.isEmpty()) {
                return null;
            }
            return Arrays.stream(values())
                    .filter(item -> Objects.equals(item.code, normalized))
                    .findFirst()
                    .orElse(null);
        }
    }
}

