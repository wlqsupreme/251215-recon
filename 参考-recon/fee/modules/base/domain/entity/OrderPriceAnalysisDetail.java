package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单价格分析明细表
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("order_price_analysis_detail")
@Schema(description = "订单价格分析明细表")
public class OrderPriceAnalysisDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 订单分析主表ID
     */
    @Schema(description = "订单分析主表ID")
    private Long orderPriceAnalysisReferenceId;

    /**
     * 海外仓SKU
     */
    @Schema(description = "海外仓SKU")
    private String overseasWarehouseSku;

    /**
     * Item
     */
    @Schema(description = "Item")
    private String item;

    /**
     * 数量
     */
    @Schema(description = "数量")
    private Integer qty;

    /**
     * 原表创建时间
     */
    @Schema(description = "原表创建时间")
    private LocalDateTime sourceCreatedTime;

    /**
     * 原表更新时间
     */
    @Schema(description = "原表更新时间")
    private LocalDateTime sourceUpdatedTime;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 更新人
     */
    @Schema(description = "更新人")
    private String updatedBy;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;
}

