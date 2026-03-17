package org.bsq.tms.fee.modules.reconciliation.domain.enums;

import lombok.Getter;

/**
 * 差异类型枚举
 */
@Getter
public enum DiffType {
    NORMAL("NORMAL", "正常"),
    QTY_DIFF("QTY_DIFF", "计数差异"),  // 计费数量不一致
    AMOUNT_DIFF("AMOUNT_DIFF", "金额差异"),  // 金额不一致
    WEIGHT_DIFF("WEIGHT_DIFF", "重量差异"),  // 重量不一致
    VOLUME_DIFF("VOLUME_DIFF", "体积差异"),  // 体积不一致（尺寸差异的一部分）
    BOX_DIFF("BOX_DIFF", "箱数差异"),
    SKU_DIFF("SKU_DIFF", "SKU数差异"),
    UNIT_PRICE_DIFF("UNIT_PRICE_DIFF", "单价差异"),  // 单价不一致
    DIMENSION_DIFF("DIMENSION_DIFF", "尺寸差异"),  // 长 or 宽 or 高 or 体积任意一个不一致
    FEE_ITEM_DIFF("FEE_ITEM_DIFF", "费用项差异"),  // "费用计提最小费用项"不一致
    ZONE_DIFF("ZONE_DIFF", "分区异常"),  // 分区不一致（仅针对特定业务类型）
    // NOT_ONLINE("NOT_ONLINE", "未上网"),  // 订单存在费用项但尾程轨迹中没有上网（仅针对特定业务类型）// TODO: 下一个迭代开发
    DUPLICATE_CHARGE("DUPLICATE_CHARGE", "重复收"),  // 同一订单号+费用项在多个月份收取过
    PENDING_BILL("PENDING_BILL", "待出账单"),  // 计提时间60天内未匹配到账单（仅费用计提维度）
    NO_BILL("NO_BILL", "未出账单"),  // 计提时间超过60天未匹配到账单（仅费用计提维度）
    NO_ACCRUAL("NO_ACCRUAL", "未计提"),  // 有账单数据但计提数据没有
    ERROR("ERROR", "对账异常"),
    CLEARED("CLEARED", "已清空");  // 用户清空差异标记，tag_source必须为1

    private final String code;
    private final String desc;

    DiffType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static DiffType fromCode(String code) {
        if (code == null) {
            return NORMAL;
        }
        for (DiffType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return NORMAL;
    }
}

