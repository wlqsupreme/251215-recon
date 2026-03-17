package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * ISA订单明细DTO
 * 根据ISA号查询warehouse_order和warehouse_order_detail表返回的数据
 * 
 * <p>用于TOB尾程费计算场景，包含以下字段：
 * <ul>
 *   <li>item - 产品编号</li>
 *   <li>overseasSku - 海外仓SKU</li>
 *   <li>quantity - 数量</li>
 *   <li>lengthCm/widthCm/heightCm - 长宽高(cm)</li>
 *   <li>volumeCbm - 体积(m³)</li>
 *   <li>weightKg - 重量(kg)</li>
 *   <li>isa - ISA单号</li>
 *   <li>businessCode - 业务单号</li>
 * </ul>
 */
@Data
public class IsaOrderDetailDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主表ID
     */
    private Long orderId;

    /**
     * 明细ID
     */
    private Long detailId;

    /**
     * 产品编号（item）
     */
    private String item;

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * 数量
     */
    private BigDecimal quantity;

    /**
     * 长度(cm)
     */
    private BigDecimal lengthCm;

    /**
     * 长度(inch)
     */
    private BigDecimal lengthIn;

    /**
     * 宽度(cm)
     */
    private BigDecimal widthCm;

    /**
     * 宽度(inch)
     */
    private BigDecimal widthIn;

    /**
     * 高度(cm)
     */
    private BigDecimal heightCm;

    /**
     * 高度(inch)
     */
    private BigDecimal heightIn;

    /**
     * 体积(m³)
     */
    private BigDecimal volumeCbm;

    /**
     * 重量(kg)
     */
    private BigDecimal weightKg;

    /**
     * 重量(lbs)
     */
    private BigDecimal weightLbs;

    /**
     * ISA单号
     */
    private String isa;

    /**
     * ISA单号
     */
    private String trackingNo;

    /**
     * 业务单号
     */
    private String businessCode;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * FC code（目的仓）
     */
    private String fcCode;

    /**
     * 物流承运商代码
     */
    private String carrierCode;

    /**
     * 运输方式
     */
    private String shippingMethod;

    /**
     * 运输渠道
     */
    private String shippingChannel;

    private Integer palletQty;

    private Integer extraPalletQty;
}

