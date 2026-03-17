package org.bsq.tms.fee.common.constants;

/**
 * ToB价卡导入错误消息常量类
 */
public class TobImportErrorMessages {

    // ==================== 通用错误 ====================
    public static final String REQUIRED_FIELD_INCOMPLETE = "必填项不完整";

    // ==================== 起始仓FC code ====================
    public static final String ORIGIN_FC_CODE_NOT_EXISTS = "【起始仓FC code】不存在";

    // ==================== 目的仓FC code ====================
    public static final String DEST_FC_CODE_NOT_EXISTS = "【目的仓FC code】不存在";

    // ==================== FC code相关 ====================
    public static final String FC_CODE_CANNOT_BE_SAME = "【起始仓FC code】和【目的仓FC code】不能相同";

    // ==================== 运输方式 ====================
    public static final String DELIVERY_MODE_INVALID = "【运输方式】只能是卡派或搬仓";

    // ==================== 发货模式 ====================
    public static final String SHIPPING_MODE_INVALID = "【发货模式】只能是按车，按托";

    // ==================== 托盘类型 ====================
    public static final String PALLET_TYPE_INVALID = "【托盘类型】只能是标准托盘 或超长托盘";
    public static final String PALLET_TYPE_REQUIRED_WHEN_BY_PALLET = "当发货模式=按托时，托盘类型必填";
    public static final String CAR_TYPE_REQUIRED_WHEN_BY_PALLET = "当发货模式 = 按车，托盘类型不可填";

    // ==================== 数量范围 ====================
    public static final String QUANTITY_RANGE_MISSING_KEYWORD = "【数量范围】必须要包含：数量范围、数字和（＞ ≥ ＜ ≤ ＝其中至少1个符号）";
    public static final String QUANTITY_RANGE_FORMAT_ERROR = "【数量范围】格式不正确，请阅读操作说明后重新编辑上传";
    public static final String QUANTITY_RANGE_OVERLAP = "第%s行的【数量范围】区间有重叠交叉，请修改后重新导入";
    public static final String QUANTITY_RANGE_GAP_WARNING = "同一条件下，您导入的数量范围未能覆盖所有数值。系统发现缺少以下区间：\n%s\n请补充缺失的区间数据，确保范围连续且完整，然后重新导入。";

    // ==================== 价格 ====================
    public static final String PRICE_INVALID_FORMAT = "【价格】只能是大于0小于999999999的数字";

    // ==================== 单位 ====================
    public static final String UNIT_INVALID = "【计费单位】只能是/车 或 /托";

    // ==================== 币种 ====================
    public static final String CURRENCY_NOT_EXISTS = "【币种】不存在";

    // ==================== 生效日期 ====================
    public static final String EFFECTIVE_DATE_FORMAT_ERROR = "生效日期格式不正确";

    // ==================== 数据重复 ====================
    public static final String DATA_DUPLICATE = "数据重复";

    private TobImportErrorMessages() {
    }
}

