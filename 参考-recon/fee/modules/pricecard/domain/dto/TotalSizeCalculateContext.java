package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 总尺寸计算上下文
 * 使用总尺寸信息进行表达式匹配和公式计算
 * 总重量传给表达式字段名为weight
 * 总数量传给公式的是pcsCount
 *
 * @author system
 * @since 2025-12-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TotalSizeCalculateContext {

    // ==================== 总尺寸信息（在总体计算时直接使用这些字段名） ====================

    /**
     * 总重量（传给表达式字段名为weight）
     */
    private BigDecimal weight;

    /**
     * 重量单位
     */
    private String weightUnit;

    /**
     * 总体积（传给表达式字段名为volume）
     */
    private BigDecimal volume;

    /**
     * 总数量（传给公式字段名为pcsCount）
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

