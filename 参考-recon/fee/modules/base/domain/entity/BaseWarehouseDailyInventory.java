package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * WMS仓库日库存数据表
 */
@Data
@TableName("base_warehouse_daily_inventory")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class BaseWarehouseDailyInventory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 仓库名称
     */
    private String warehouseName;

    /**
     * SKU
     */
    private String sku;

    /**
     * 库存数量
     */
    private Integer inventoryQty;

    /**
     * 毛重
     */
    private BigDecimal grossWeight;

    /**
     * 体积
     */
    private BigDecimal volume;

    /**
     * 长
     */
    private BigDecimal length;

    /**
     * 宽
     */
    private BigDecimal width;

    /**
     * 高
     */
    private BigDecimal height;

    /**
     * 海外仓SKU
     */
    private String overseasWarehouseSku;

    /**
     * 是否不良品
     */
    private String isDefective;

    /**
     * 库龄
     */
    private String inventoryAge;

    /**
     * 渠道
     */
    private String channel;

    /**
     * 同步日期(yyyy-MM-dd)
     */
    private LocalDate syncDate;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 更新时间
     */
    private Date updatedTime;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 来源系统创建时间
     */
    private Date sourceCreatedTime;

    /**
     * 来源系统更新时间
     */
    private Date sourceUpdatedTime;

    /**
     * 删除标志（0=未删除，1=已删除）
     */
    private Integer isDeleted;
}
