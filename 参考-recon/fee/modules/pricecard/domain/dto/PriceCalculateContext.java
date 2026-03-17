package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 价格计算上下文（扁平化结构，用于表达式计算）
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceCalculateContext {

    // ==================== 基础信息 ====================
    
    /**
     * 价卡ID
     */
    private Long priceCardId;

    // ==================== 商品信息 ====================
    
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
     * 体积（计算得出）
     */
    private BigDecimal volume;

    /**
     * 三边之和（计算得出）
     */
    private BigDecimal edgeSum;

    // ==================== 入库信息 ====================
    
    /**
     * 入库属性：标准、退货
     */
    private String inboundChannels;

    /**
     * 国际运输方式：整柜、散货
     */
    private String internationalTransportMethods;

    /**
     * 入库方式：托盘、按箱
     */
    private String inboundMethods;

    /**
     * 柜型：20 GP等
     */
    private String containerType;

    /**
     * SKU种类
     */
    private Integer skuKinds;

    /**
     * 托盘数量（入库）
     */
    private Integer inboundPalletCount;

    // ==================== 仓租信息 ====================
    
    /**
     * 入库通过：标准、退货
     */
    private String inboundPassTypes;

    /**
     * 库存类型：良品、不良品
     */
    private String inventoryTypes;

    /**
     * 计算类型：单日库存费、累计库存费
     */
    private String calculationTypes;

    /**
     * 库龄
     */
    private Integer inventoryAge;

    /**
     * 库龄单位：天、周、月
     */
    private String inventoryAgeUnit;

    /**
     * 计算单位：件数、体积、重量
     */
    private String calculateUnit;

    /**
     * 计算数量
     */
    private BigDecimal calculateCount;

    // ==================== 出库信息 ====================
    
    /**
     * 订单属性：to C、to B
     */
    private String orderTypes;

    /**
     * 运输方式：快递、卡派
     */
    private String shippingMethods;

    /**
     * 是否自提：自提、非自提
     */
    private String pickupTypes;

    /**
     * 加急：否、是
     */
    private String isExpedited;

    /**
     * 箱数
     */
    private Integer boxCount;

    /**
     * 托盘类型
     */
    private String palletType;

    /**
     * 托盘数（出库）
     */
    private Integer outboundPalletCount;

    /**
     * SKU种类数（出库）
     */
    private Integer outboundSkuCount;

    /**
     * 箱唛数
     */
    private BigDecimal boxSourceCount;

    /**
     * 托唛数
     */
    private Integer palletSourceCount;

    /**
     * SKU标签数
     */
    private Integer skuLabelToCount;

    /**
     * 更换标签数
     */
    private Integer replaceLabelToCount;

    /**
     * 自提暂存天数
     */
    private BigDecimal selfTakeDayCount;
}

