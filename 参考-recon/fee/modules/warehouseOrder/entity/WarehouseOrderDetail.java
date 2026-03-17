package org.bsq.tms.fee.modules.warehouseOrder.entity;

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
 * 仓库单据明细表
 */
@Data
@TableName("warehouse_order_detail")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WarehouseOrderDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联主表ID
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 关键业务单号(冗余)
     */
    @TableField("business_code")
    private String businessCode;

    /**
     * 业务类型(冗余)
     */
    @TableField("business_type")
    private String businessType;

    /**
     * 海外仓SKU
     */
    @TableField("overseas_sku")
    private String overseasSku;

    /**
     * 产品编号（item）
     */
    @TableField("item")
    private String item;

    /**
     * 数量
     */
    @TableField("quantity")
    private BigDecimal quantity;

    /**
     * 产品标
     */
    @TableField("product_label")
    private BigDecimal productLabel;

    /**
     * 外箱标
     */
    @TableField("box_label")
    private BigDecimal boxLabel;

    /**
     * 托盘标
     */
    @TableField("pallet_label")
    private BigDecimal palletLabel;

    /**
     * 托盘数
     */
    @TableField("pallet_quantity")
    private BigDecimal palletQuantity;

    /**
     * 超长托盘数
     */
    @TableField("extra_pallet_quantity")
    private BigDecimal extraPalletQuantity;

    /**
     * 箱数
     */
    @TableField("box_quantity")
    private BigDecimal boxQuantity;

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
}