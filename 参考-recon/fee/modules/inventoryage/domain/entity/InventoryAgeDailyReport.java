package org.bsq.tms.fee.modules.inventoryage.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 库龄日报表实体类
 */
@Data
@TableName(value = "inventory_age_daily_report")
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class InventoryAgeDailyReport {
    /** 主键ID */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 业务日期 */
    private Date snapshotDate;

    /** 仓库代码 */
    private String warehouseId;

    /** 仓库名称 */
    private String warehouseName;

    /** Item */
    private String sku;

    /** 入库日期 */
    private Date inboundDate;

    /** 渠道代码 */
    private String channel;

    /** 渠道名称 */
    private String channelName;

    /** 在库库存 */
    private Integer qty;

    /** 库存体积 */
    private BigDecimal volume;

    /** 库龄 */
    private Integer age;

    /** 创建时间 */
    private Date createdTime;

    /** 更新时间 */
    private Date updatedTime;
}