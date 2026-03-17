package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.util.Date;
import lombok.Data;

/**
 * 系统商品表（简化字段，用于费用计提列表关联）
 * 对应表：base_system_goods
 */
@TableName("base_system_goods")
@Data
public class BaseSystemGoods {

    private Long id;

    /**
     * Item(旧名sku)
     */
    private String sku;

    /**
     * 品线
     */
    private String productLine;

    /**
     * 一级类目（大类）
     */
    private String bigType;

    /**
     * 中类
     */
    private String mediumType;

    /**
     * 三级类目（小类）
     */
    private String smallType;

    /**
     * Model（老型号）
     */
    private String oldSku;

    /**
     * 商品重量（KG）
     */
    private BigDecimal weight;

    /**
     * 商品体积
     */
    private BigDecimal volume;

    /**
     * 内盒包装-长（CM）
     */
    private BigDecimal innerBoxLong;

    /**
     * 内盒包装-宽（CM）
     */
    private BigDecimal innerBoxWide;

    /**
     * 内盒包装-高（CM）
     */
    private BigDecimal innerBoxHeight;

    /**
     * 内盒包装-长（inch）
     */
    private BigDecimal innerBoxLongInch;

    /**
     * 内盒包装-宽（inch）
     */
    private BigDecimal innerBoxWideInch;

    /**
     * 内盒包装-高（inch）
     */
    private BigDecimal innerBoxHeightInch;

    /**
     * 内盒包装-毛重（lbs）
     */
    private BigDecimal innerBoxGrossWeightLbs;

    private Date sourceCreatedTime;

    private Date sourceUpdatedTime;
}


