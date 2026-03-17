package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 单个商品项计算上下文
 * 包含单个item的尺寸信息和总尺寸信息
 * 单个重量传给表达式字段名为weight，总重量传给表达式字段名为weightSku
 * 单个数量传给公式的是pcsCount，总数量传给公式的是pcsCountSku
 *
 * @author system
 * @since 2025-12-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemCalculateContext {

    // ==================== 单个商品项尺寸信息（传给表达式的字段名） ====================

    /**
     * 型号
     */
    private String model;

    /**
     * 单个重量（传给表达式字段名为weight）
     */
    private BigDecimal weightSku;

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

    /**
     * 单个数量（传给公式的字段名为pcsCount）
     */
    private BigDecimal pcsCountSku;

    private BigDecimal weightBox;

    private BigDecimal boxCountSku;

    // ==================== 总尺寸信息（传给表达式的字段名带Sku后缀） ====================

    /**
     * 总重量（传给表达式字段名为weightSku）
     */
    private BigDecimal weight;

    /**
     * 总体积（传给表达式字段名为volumeSku）
     */
    private BigDecimal volumeSku;

    /**
     * 总数量（传给公式的字段名为pcsCountSku）
     */
    private BigDecimal pcsCount;

    // ==================== 业务字段 ====================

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
     * 柜型：20 GP等
     */
    private String containerType;

    /**
     * 柜数
     */
    private BigDecimal containerCount;

    /**
     * SKU种类
     */
    private BigDecimal skuKinds;

    /**
     * 托数
     */
    private BigDecimal palletCount;

    /**
     * 箱数
     */
    private BigDecimal boxCount;

    /**
     * 库存类型：良品、不良品
     */
    private String inventoryType;

    /**
     * 计费类型：单日库存费、累计库存费
     */
    private String chargeType;

    /**
     * 库龄(天)
     */
    private BigDecimal inventoryAgeDay;

    /**
     * 库龄(月)
     */
    private BigDecimal inventoryAgeMonth;

    /**
     * 订单属性：to C、to B
     */
    private String orderAttr;

    /**
     * 派送方式
     */
    private String deliveryMode;

    /**
     * 是否自提
     */
    private Boolean selfPickupFlag;

    /**
     * 是否加急
     */
    private Boolean urgentFlag;

    /**
     * 托盘类型
     */
    private String palletType;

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
     * 当前日期
     */
    private String currentDate;
}

