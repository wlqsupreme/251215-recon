package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 出库费用计算上下文
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboundCalculateContext {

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

    // ==================== 出库特有字段 ====================
    
    /**
     * 订单属性：to C、to B
     */
    private String orderAttr;

    /**
     * 运输方式：快递、卡派
     */
    private String shippingMethod;

    /**
     * 是否自提：自提、非自提
     */
    private Boolean selfPickupFlag;

    /**
     * 是否加急：是、否
     */
    private Boolean urgentFlag;

    /**
     * 托盘类型
     */
    private String palletType;

    /**
     * 托盘数
     */
    private BigDecimal palletCount;

    /**
     * 箱数
     */
    private BigDecimal boxCount;

    private BigDecimal pcsCount;

    /**
     * SKU种类
     */
    private BigDecimal skuKinds;

    /**
     * 箱唛数
     */
    private BigDecimal boxMarkCount;

    /**
     * 托唛数
     */
    private BigDecimal palletMarkCount;

    /**
     * SKU标签数
     */
    private BigDecimal skuTagCount;

    /**
     * 更换标签数
     */
    private BigDecimal changeTagCount;

    /**
     * ASIN标签数
     */
    private BigDecimal asinTagCount;

    /**
     * 透明标签数
     */
    private BigDecimal trnTagCount;

    /**
     * 自提暂存天数
     */
    private BigDecimal selfPickupDays;
    /**
     * 生效日期
     */
    private String currentDate;
}

