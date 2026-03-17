package org.bsq.tms.fee.common.constants;

/**
 * 价卡常量定义
 *
 * @author system
 * @since 2025-10-14
 */
public final class PriceCardConstants {

    /**
     * 数量条件名称（中文）
     */
    public static final String QUANTITY_CONDITION_NAME = "数量";

    public static final String EXCEED = "超出";

    public static final String YES = "是";
    public static final String NO = "否";

    public static final String EC_ADD_CONFIG_PUSH = "sync_ec_add_config_push";
    public static final String EC_DISABLE_CONFIG_PUSH = "sync_ec_disable_config_push";

    /**
     * 数量条件代码（英文）
     */
    public static final String QUANTITY_CONDITION_CODE = "number";

    private PriceCardConstants() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * 价卡类型
     */
    public static final class CardType {
        /** TOB价卡 */
        public static final String TOB = "tob";
        /** 仓库价卡 */
        public static final String WAREHOUSE = "warehouse";

        private CardType() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * 价卡状态
     */
    public static final class Status {
        /** 已废弃 */
        public static final Integer DEPRECATED = -1;
        /** 不可用 */
        public static final Integer DISABLED = 0;
        /** 启用中 */
        public static final Integer ENABLED = 1;

        private Status() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * 状态标签
     */
    public static final class StatusLabel {
        /** 已废弃 */
        public static final String DEPRECATED = "已废弃";
        /** 不可用 */
        public static final String DISABLED = "不可用";
        /** 启用中 */
        public static final String ENABLED = "启用中";

        private StatusLabel() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * 排序方式
     */
    public static final class Order {
        /** 升序 */
        public static final String ASC = "asc";
        /** 降序 */
        public static final String DESC = "desc";

        private Order() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * 系统默认值
     */
    public static final class System {
        /** 默认用户名 */
        public static final String DEFAULT_USERNAME = "system";

        private System() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * 日期时间格式
     */
    public static final class DateTimePattern {
        /** 日期时间格式 */
        public static final String DATETIME = "yyyy-MM-dd HH:mm:ss";
        /** 日期格式 */
        public static final String DATE = "yyyy-MM-dd";
        /** 时间戳格式 */
        public static final String TIMESTAMP = "yyyyMMddHHmmss";

        private DateTimePattern() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * Excel相关常量
     */
    public static final class Excel {
        /** Excel内容类型 */
        public static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        /** TOB价卡列表文件名前缀 */
        public static final String TOB_FILE_PREFIX = "TOB价卡列表_";
        /** 仓库价卡列表文件名前缀 */
        public static final String WAREHOUSE_FILE_PREFIX = "仓库价卡列表_";
        /** Excel文件扩展名 */
        public static final String FILE_EXTENSION = ".xlsx";

        private Excel() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * 参与分仓分账
     */
    public static final class ParticipateAllocation {
        /** 是 */
        public static final Integer YES = 1;
        /** 否 */
        public static final Integer NO = 0;
        /** 是标签 */
        public static final String YES_LABEL = "是";
        /** 否标签 */
        public static final String NO_LABEL = "否";

        private ParticipateAllocation() {
            throw new UnsupportedOperationException("Utility class");
        }
    }
}

