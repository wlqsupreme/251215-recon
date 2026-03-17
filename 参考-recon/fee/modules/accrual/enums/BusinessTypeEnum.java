package org.bsq.tms.fee.modules.accrual.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务类型枚举
 * 根据计提流程图定义的具体业务场景
 */
@Getter
@AllArgsConstructor
public enum BusinessTypeEnum {

    // ========== 出库业务类型 ==========
    
    /**
     * 海外仓转海外仓
     */
    OUT_O2O("OUT_O2O", "海外仓转海外仓"),
    
    /**
     * 海外仓转平台仓
     */
    OUT_O2P("OUT_O2P", "海外仓转平台仓"),
    
    /**
     * VCPO (business_type=OUT_SALES && channel_code=AMZVC && vc_type=COLLECT/PREPAID)
     */
    OUT_VCPO("OUT_VCPO", "VCPO"),
    
    /**
     * WMT1P (business_type=OUT_SALES_2B && channel_code=WMT1P)
     */
    OUT_WMT1P("OUT_WMT1P", "WMT1P"),
    
    /**
     * 2B贸易出库单 (business_type=OUT_SALES_2B && channel_code not in AMZVC&&WMT1P)
     */
    OUT_SALES_2B("OUT_SALES_2B", "2B贸易出库单"),

    OUT_SALES_2B_EC("OUT_SALES_2B_EC", "2B贸易出库单易仓履约"),

    OUT_SALES("OUT_SALES", "销售出库单"),
    /**
     * VC-DF (business_type=OUT_SALES && channel_code=AMZVC && vc_type=DF)
     */
    OUT_VC_DF("OUT_VC_DF", "VC-DF"),
    
    /**
     * 一件代发 (business_type=OUT_SALES && channel_code not in AMZVC&&WMT1P)
     */
    OUT_SALES_1D("OUT_SALES_1D", "一件代发"),
    
    /**
     * 客服补发 (business_type=OUT_REISSUE)
     */
    OUT_REISSUE("OUT_REISSUE", "客服补发"),
    
    /**
     * 仓内报废 (business_type=OUT_SCRAP)
     */
    OUT_SCRAP("OUT_SCRAP", "仓内报废"),

    // ========== 入库业务类型 ==========
    
    /**
     * 国内发海外仓 (IN_D2O)
     */
    IN_D2O("IN_D2O", "国内发海外仓"),
    
    /**
     * 供应商发海外仓 (IN_S2O)
     */
    IN_S2O("IN_S2O", "供应商发海外仓"),
    
    /**
     * 海外仓转海外仓 (IN_O2O)
     */
    IN_O2O("IN_O2O", "海外仓转海外仓"),
    
    /**
     * 退件入库 (IN_RETURN)
     */
    IN_RETURN("IN_RETURN", "退件入库"),

    // ========== 其他业务类型 ==========
    
    /**
     * 仓租
     */
    STORAGE_RENT("STORAGE_RENT", "仓租"),
    
    /**
     * 增值服务
     */
    VALUE_ADDED_SERVICE("VALUE_ADDED_SERVICE", "增值服务"),
    
    /**
     * 其他
     */
    OTHER("OTHER", "其他");

    private final String code;
    private final String name;

    /**
     * 根据代码获取枚举
     *
     * @param code 代码
     * @return 枚举值
     */
    public static BusinessTypeEnum fromCode(String code) {
        for (BusinessTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return OTHER;
    }
}
