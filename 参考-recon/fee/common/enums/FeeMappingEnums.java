package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 费用映射相关枚举
 */
public final class FeeMappingEnums {

    private FeeMappingEnums() {
    }

    /**
     * 分类类型
     */
    @Getter
    @AllArgsConstructor
    public enum CategoryType {
        BIZ("BIZ", "业务分类"),
        FEE("FEE", "费用分类"),
        FINANCE("FINANCE", "财务分类");

        private final String code;
        private final String description;
    }

    /**
     * 分类层级
     */
    @Getter
    @AllArgsConstructor
    public enum CategoryLevel {
        LEVEL_1(1, "一级"),
        LEVEL_2(2, "二级"),
        LEVEL_3(3, "最小维度");

        private final Integer level;
        private final String description;
    }

    /**
     * 来源
     */
    @Getter
    @AllArgsConstructor
    public enum Source {
        UI("UI", "前端创建"),
        IMPORT("IMPORT", "导入生成");

        private final String code;
        private final String description;
    }

    /**
     * 导入错误类型
     */
    @Getter
    @AllArgsConstructor
    public enum ImportErrorCode {
        HEADER_INVALID("HEADER_INVALID", "列表头错误,请编辑后重新导入"),
        SERVICE_PROVIDER_NOT_FOUND("SERVICE_PROVIDER_NOT_FOUND", "倍思奇服务商不存在"),
        MAPPING_DUPLICATED("MAPPING_DUPLICATED", "费用映射已存在，请重新检查导入"),
        CATEGORY_NOT_CONFIGURED("CATEGORY_NOT_CONFIGURED", "分类未维护或未启用"),
        DATA_INVALID("DATA_INVALID", "导入数据格式错误");

        private final String code;
        private final String message;
    }
}

