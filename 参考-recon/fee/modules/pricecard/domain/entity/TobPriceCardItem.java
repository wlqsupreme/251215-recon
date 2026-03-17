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
 * toB尾程价卡费用项表
 */
@Data
@TableName("tob_price_card_item")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class TobPriceCardItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联tob价卡ID
     */
    @TableField("price_card_id")
    private Long priceCardId;

    /**
     * 起始仓 FC code
     */
    @TableField("origin_fc_code")
    private String originFcCode;

    /**
     * 目的仓 FC code
     */
    @TableField("dest_fc_code")
    private String destFcCode;

    /**
     * 派送方式：快递/卡派/卡派_搬仓
     */
    @TableField("delivery_mode")
    private String deliveryMode;

    /**
     * 发货模式：按车/按托
     */
    @TableField("shipping_mode")
    private String shippingMode;

    /**
     * 托盘类型：标准托盘/超长托盘
     */
    @TableField(value = "pallet_type", updateStrategy = FieldStrategy.ALWAYS)
    private String palletType;

    /**
     * 数量范围
     */
    @TableField(value = "quantity_range", updateStrategy = FieldStrategy.ALWAYS)
    private String quantityRange;

    /**
     * 价格
     */
    @TableField("price")
    private BigDecimal price;

    /**
     * 币种
     */
    @TableField("currency")
    private String currency;

    /**
     * 单位：/车/托
     */
    @TableField("unit")
    private String unit;

    /**
     * 生效日期
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @TableField("effective_date")
    private Date effectiveDate;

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

