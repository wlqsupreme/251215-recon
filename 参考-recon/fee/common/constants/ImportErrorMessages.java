package org.bsq.tms.fee.common.constants;

import lombok.experimental.UtilityClass;

/**
 * 仓库价卡导入错误提示信息常量类
 * 统一管理所有导入校验相关的错误提示信息
 *
 * @author system
 * @date 2025-10-16
 */
@UtilityClass
public class ImportErrorMessages {

    // ==================== 必填项校验 ====================

    /**
     * 费项分类必填
     */
    public static final String FEE_CATEGORY_REQUIRED = "【费项分类】必填项不完整";

    /**
     * 费用项必填
     */
    public static final String FEE_ITEM_REQUIRED = "【费用项】必填项不完整";

    /**
     * 收费金额1必填
     */
    public static final String CHARGED_AMOUNT1_REQUIRED = "【收费金额1】必填项不完整";

    /**
     * 计费单位1必填
     */
    public static final String BILLING_UNIT1_REQUIRED = "【计费单位1】必填项不完整";

    // ==================== 数值字段校验 ====================

    /**
     * 封顶费必须是正整数
     */
    public static final String MAX_CHARGE_POSITIVE_INTEGER = "【封顶费】必须是正整数";

    /**
     * 封顶费不能包含小数
     */
    public static final String MAX_CHARGE_NO_DECIMAL = "【封顶费】必须是正整数，不能包含小数";

    /**
     * 封顶费必须是有效的正整数
     */
    public static final String MAX_CHARGE_INVALID = "【封顶费】必须是有效的正整数";

    /**
     * 数值字段必须大于等于0
     */
    public static final String NUMERIC_NON_NEGATIVE = "%s必须大于或等于0，不能为负数";

    /**
     * 数值字段必须是有效数值
     */
    public static final String NUMERIC_INVALID = "%s必须是有效的数值";

    // ==================== 字典值校验 ====================

    /**
     * 费项分类字典值错误
     */
    public static final String FEE_CATEGORY_DICT_ERROR = "【费项分类】只能填写：入库费、仓租费或出库费";

    /**
     * 入库属性字典值错误
     */
    public static final String INBOUND_ATTR_DICT_ERROR = "【入库属性】只能填写：标准或退货";

    /**
     * 国际运输方式字典值错误
     */
    public static final String TRANSPORT_MODE_DICT_ERROR = "【国际运输方式】只能填写：整柜或散货";

    /**
     * 入库方式字典值错误
     */
    public static final String INBOUND_MODE_DICT_ERROR = "【入库方式】只能填写：托盘或按箱";

    /**
     * 库存类型字典值错误
     */
    public static final String INVENTORY_TYPE_DICT_ERROR = "【库存类型】只能填写：良品或不良品";

    /**
     * 派送方式字典值错误
     */
    public static final String DELIVERY_MODE_DICT_ERROR = "【派送方式】只能填写：快递或卡派";

    /**
     * 订单属性字典值错误
     */
    public static final String ORDER_ATTR_DICT_ERROR = "【订单属性】只能填写：to C、to B或销毁";

    /**
     * 是否参与分仓分渠道字典值错误
     */
    public static final String PARTICIPATE_ALLOCATION_DICT_ERROR = "【是否参与分仓分渠道】只能填写：是或否";

    /**
     * 计费单位1必填
     */
    public static final String BILLING_UNIT_REQUIRED = "【计费单位】必填，只能填写指定内容，请阅读导入模板中的操作说明";

    // ==================== 条件字段校验 ====================

    /**
     * 入库费-入库属性必填
     */
    public static final String INBOUND_FEE_INBOUND_ATTR_REQUIRED = "当【费项分类】为入库费时，【入库属性】必填";

    /**
     * 入库费-国际运输方式必填
     */
    public static final String INBOUND_FEE_TRANSPORT_MODE_REQUIRED = "当【费项分类】为入库费时，【国际运输方式】必填";

    /**
     * 入库费-入库方式必填
     */
    public static final String INBOUND_FEE_INBOUND_MODE_REQUIRED = "当【费项分类】为入库费时，【入库方式】必填";

    /**
     * 仓租费-入库属性必填
     */
    public static final String STORAGE_FEE_INBOUND_ATTR_REQUIRED = "当【费项分类】为仓租费时，【入库属性】必填";

    /**
     * 仓租费-库存类型必填
     */
    public static final String STORAGE_FEE_INVENTORY_TYPE_REQUIRED = "当【费项分类】为仓租费时，【库存类型】必填";

    /**
     * 出库费-派送方式必填
     */
    public static final String OUTBOUND_FEE_DELIVERY_MODE_REQUIRED = "当【费项分类】为出库费时，【派送方式】必填";

    /**
     * 出库费-订单属性必填
     */
    public static final String OUTBOUND_FEE_ORDER_ATTR_REQUIRED = "当【费项分类】为出库费时，【订单属性】必填";

    // ==================== 计费条件和规则校验 ====================

    /**
     * 条件规则有值时，计费条件不能为空
     */
    public static final String CONDITION_RULE_EXISTS_CONDITION_REQUIRED = "【条件规则%d】有值时，【计费条件%d】不能为空";

    /**
     * 计费条件不是有效的计费条件
     */
    public static final String BILLING_CONDITION_INVALID = "【计费条件%d】不是有效的计费条件：%s";

    /**
     * 计费条件有值时，条件规则不能为空
     */
    public static final String CONDITION_EXISTS_RULE_REQUIRED = "【计费条件%d】有值时，【条件规则%d】不能为空";

    /**
     * 条件规则无法识别
     */
    public static final String CONDITION_RULE_UNRECOGNIZED = "【条件规则%d】无法识别，请阅读导入模板中的操作说明";

    /**
     * 计费条件配置错误
     */
    public static final String BILLING_CONDITION_CONFIG_ERROR = "【计费条件%d】配置错误";

    /**
     * 枚举类型条件值错误
     */
    public static final String ENUM_CONDITION_VALUE_ERROR = "【计费条件%d-%s】只能是：%s";

    /**
     * 布尔类型条件值错误
     */
    public static final String BOOLEAN_CONDITION_VALUE_ERROR = "【计费条件%d-%s】只能是：true/false 或 是/否";

    // ==================== 其他 ====================

    /**
     * 数据重复
     */
    public static final String DATA_DUPLICATE = "第%s行数据重复";

    /**
     * 区间交叉
     */
    public static final String RANGE_OVERLAP = "第%d,%d行的【%s】中的数值区间有重叠交叉，请修改后重新导入";

    /**
     * 范围断层警告
     */
    public static final String RANGE_GAP_WARNING = "同一条件下，您导入的数值范围未能覆盖所有数值。系统发现缺少以下区间：\n%s\n请补充缺失的区间数据，确保范围连续且完整，然后重新导入。";

    /**
     * 库龄与计费单位不匹配
     */
    public static final String STORAGE_AGE_UNIT_MISMATCH = "【计费条件%d】为%s时，【计费单位%d】必须选择带%s的单位";

    /**
     * 标签数参数冲突
     */
    public static final String TAG_COUNT_CONFLICT = "【计费条件】中只能包含箱唛数、托唛数、更换标签数、SKU标签数中的一个，不能同时出现多个";
}

