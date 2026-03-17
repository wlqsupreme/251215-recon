package org.bsq.tms.fee.modules.warehouseOrder.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

/**
 * 推送业务单据扩展信息请求DTO（扁平化参数结构）
 * 用于pushBusinessOrderExtras接口，明细行和主表行的参数放在同一层
 */
@Data
public class BusinessOrderExtrasParam {

    // ========== 主表字段 ==========
    
    /**
     * 业务类型
     */
    @NotBlank(message = "业务类型不能为空")
    private String businessType;

    /**
     * 关键业务单号
     */
    @NotBlank(message = "关键业务单号不能为空")
    private String businessCode;
    /**
     * ISA号
     */
    private String isa;

    /**
     * 是否整车
     */
    private String isFullTruck;

    // ========== 明细表字段 ==========
    
    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * 产品编号（item）
     */
    @NotBlank(message = "产品编号不能为空")
    private String item;

    /**
     * 产品标
     */
    private BigDecimal productLabel;

    /**
     * 外箱标
     */
    private BigDecimal boxLabel;

    /**
     * 托盘标
     */
    private BigDecimal palletLabel;

    /**
     * 托盘数
     */
    private BigDecimal palletQuantity;

    /**
     * 超长托盘数
     */
    private BigDecimal extraPalletQuantity;
}
