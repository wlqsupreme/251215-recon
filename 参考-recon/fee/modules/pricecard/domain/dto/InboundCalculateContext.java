package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 入库费用计算上下文
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundCalculateContext {

    // ==================== 商品信息（共有字段） ====================
    
    /**
     * 型号
     */
    private String model;

    /**
     * 重量
     */
    private BigDecimal weight;

    /**
     * 重量单位
     */
    private String weightUnit;

    /**
     * 长度
     */
    private BigDecimal length;

    /**
     * 宽度
     */
    private BigDecimal width;

    /**
     * 高度
     */
    private BigDecimal height;

    /**
     * 尺寸单位
     */
    private String sizeUnit;

    /**
     * 体积（计算得出：长×宽×高）
     */
    private BigDecimal volume;

    /**
     * 三边之和（计算得出：长+宽+高）
     */
    private BigDecimal edgeSum;

    // ==================== 入库特有字段 ====================
    
    /**
     * 入库属性：标准、退货
     */
    private String inboundAttr;

    /**
     * 国际运输方式：整柜、散货
     */
    private String transportMode;

    /**
     * 入库方式：托盘、按箱
     */
    private String inboundMode;

    /**
     * 运输方式：快递、卡派
     */
    private String shippingMethod;

    /**
     * 柜数
     */
    private BigDecimal containerCount;

    /**
     * 柜型：20 GP等
     */
    private String containerType;

    /**
     * SKU种类
     */
    private BigDecimal skuKinds;

    /**
     * 托数
     */
    private BigDecimal palletCount;

    private BigDecimal boxCount;

    private BigDecimal pcsCount;
    /**
     * 生效日期
     */
    private String currentDate;
}

