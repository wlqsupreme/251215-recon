package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单操作费明细表
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("order_price_fee_detail")
@Schema(description = "订单操作费明细表")
public class OrderPriceFeeDetail implements Serializable {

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
     * 1 操作费 2尾程费
     */
    @Schema(description = "1 操作费 2尾程费")
    private Integer feeType;

    /**
     * 费用金额
     */
    @Schema(description = "费用金额")
    private BigDecimal expenseAmount;

    /**
     * 费用单价
     */
    @Schema(description = "费用单价")
    private BigDecimal unitPrice;

    /**
     * 币种
     */
    @Schema(description = "币种")
    private String currencyCode;

    /**
     * 费用名称
     */
    @Schema(description = "费用名称")
    private String expenseTypeDictText;

    /**
     * 费用类型编码
     */
    @Schema(description = "费用类型编码")
    private String expenseType;

    /**
     * RMB金额
     */
    @Schema(description = "RMB金额")
    private BigDecimal rmbAmount;

    /**
     * 汇率
     */
    @Schema(description = "汇率")
    private BigDecimal currencyRate;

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

