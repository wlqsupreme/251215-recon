package org.bsq.tms.fee.modules.pricecard.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 仓库价卡费用项明细表
 */
@Data
@TableName("warehouse_price_card_item")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WarehousePriceCardItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 价卡主表ID
     */
    @TableField("price_card_id")
    private Long priceCardId;

    /**
     * 费项分类：入库费/仓租费/出库费
     */
    @TableField("fee_category")
    private String feeCategory;

    /**
     * 费用项
     */
    @TableField("fee_item")
    private String feeItem;

    /**
     * 入库属性：标准/退货
     */
    @TableField("inbound_attr")
    private String inboundAttr;

    /**
     * 国际运输方式：整柜/散货
     */
    @TableField("transport_mode")
    private String transportMode;

    /**
     * 入库方式：托盘/按箱
     */
    @TableField("inbound_mode")
    private String inboundMode;

    /**
     * 库存类型：良品/不良品
     */
    @TableField("inventory_type")
    private String inventoryType;

    /**
     * 派送方式：快递/卡派
     */
    @TableField("delivery_mode")
    private String deliveryMode;

    /**
     * 订单属性：to C/to B/销毁
     */
    @TableField("order_attr")
    private String orderAttr;

    /**
     * 计算公式（支持复杂计算）
     */
    @TableField("calculation_formula")
    private String calculationFormula;

    /**
     * 收费金额1
     */
    @TableField("charged_amount_1")
    private BigDecimal chargedAmount1;

    /**
     * 计费单位1
     */
    @TableField("billing_unit_1")
    private String billingUnit1;

    /**
     * 收费金额2
     */
    @TableField(value = "charged_amount_2", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal chargedAmount2;

    /**
     * 计费单位2
     */
    @TableField(value = "billing_unit_2", updateStrategy = FieldStrategy.ALWAYS)
    private String billingUnit2;

    /**
     * 封顶费
     */
    @TableField(value = "max_charge", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal maxCharge;

    /**
     * 是否参与分仓分渠道：0-否，1-是
     */
    @TableField("participate_allocation")
    private Integer participateAllocation;

    /**
     * 创建时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("created_time")
    private Date createdTime;

    /**
     * 更新时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("updated_time")
    private Date updatedTime;

    /**
     * 创建人
     */
    @TableField("created_by")
    private String createdBy;

    /**
     * 更新人
     */
    @TableField("updated_by")
    private String updatedBy;

    /**
     * 是否删除：0-否，1-是
     */
    @TableField("is_deleted")
    @TableLogic
    private Integer isDeleted;
}

