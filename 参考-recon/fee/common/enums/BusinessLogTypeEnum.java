package org.bsq.tms.fee.common.enums;

import lombok.Getter;

/**
 * 业务日志类型枚举
 * 用于业务日志记录时标识不同的业务类型（一级目录）
 * 一级目录下的所有操作都使用该业务类型记录日志
 *
 * @author dyson
 * @since 2025-10-14
 */
@Getter
public enum BusinessLogTypeEnum {

    /**
     * 倍思奇服务商（包含：设置付款公司、关联易仓服务商、解绑易仓服务商等操作）
     */
    BESTQI_SUPPLIER("BESTQI_SUPPLIER", "倍思奇服务商"),

    /**
     * 服务商渠道（包含：编辑承运商、编辑退货费倍数等操作）
     */
    SUPPLIER_CHANNEL("SUPPLIER_CHANNEL", "服务商渠道"),

    /**
     * 仓库价卡
     */
    WAREHOUSE_PRICE_CARD("WAREHOUSE_PRICE_CARD", "仓库价卡"),

    /**
     * ToB尾程价卡
     */
    TOB_PRICE_CARD("TOB_PRICE_CARD", "ToB尾程价卡"),

    /**
     * 计费单位
     */
    BASE_UNIT("BASE_UNIT", "计费单位"),

    /**
     * 运输方式
     */
    BASE_TRANSPORT_MODE("TRANSPORT_MODE", "运输方式"),

    /**
     * 费用映射
     */
    FEE_MAPPING("FEE_MAPPING", "费用映射"),

    /**
     * 费用补录导入
     */
    MANUAL_ENTRY_IMPORT("FEE_MANUAL_ENTRY", "费用补录导入"),

    FEE_ACCRUAL("FEE_ACCRUAL", "费用计提"),

    /**
     * 账单对账
     */
    RECONCILIATION_BILL("RECONCILIATION_BILL", "账单对账"),
    /**
     * 计提对账
     */
    RECONCILIATION_ACCRUAL("RECONCILIATION_ACCRUAL", "计提对账"),

    /**
     * 差异系数设置
     */
    RECONCILIATION_DIFF_THRESHOLD("RECONCILIATION_DIFF_THRESHOLD", "账单差异系数设置"),

    /**
     * 账单配置-账单
     */
    RECONCILIATION_BILL_STORAGE_CONFIG_THRESHOLD("RECONCILIATION_BILL_STORAGE_CONFIG_THRESHOLD", "账单配置-账单"),

    /**
     * 账单配置-仓租
     */
    RECONCILIATION_RENT_STORAGE_CONFIG_THRESHOLD("RECONCILIATION_RENT_STORAGE_CONFIG_THRESHOLD", "账单配置-仓租"),

    /**
     * 账单配置-仓租
     */
    RECONCILIATION_BILL_NO("RECONCILIATION_BILL_NO", "对账单号配置");

    /**
     * 业务类型编码
     */
    private final String code;

    /**
     * 业务类型描述
     */
    private final String description;

    BusinessLogTypeEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据编码获取枚举
     *
     * @param code 业务类型编码
     * @return 业务类型枚举
     */
    public static BusinessLogTypeEnum getByCode(String code) {
        for (BusinessLogTypeEnum businessType : BusinessLogTypeEnum.values()) {
            if (businessType.getCode().equals(code)) {
                return businessType;
            }
        }
        return null;
    }
}

