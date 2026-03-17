package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 仓租费用计算上下文
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageRentCalculateContext {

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

    // ==================== 仓租特有字段 ====================
    
    /**
     * 入库属性：标准、退货
     */
    private String inboundAttr;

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
     * 件数
     */
    private BigDecimal pcsCount;

    /**
     * 托数
     */
    private BigDecimal palletCount;
    /**
     * 生效日期
     */
    private String currentDate;
}

