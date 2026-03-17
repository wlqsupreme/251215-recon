package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单费用明细匹配结果DTO
 * 用于返回三表关联查询的结果
 * 
 * @author tms
 * @since 2025-12-02
 */
@Data
public class OrderFeeDetailMatchDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单分析主表ID
     */
    private Long orderAnalysisId;

    /**
     * 平台订单号
     */
    private String platformOrderNo;

    /**
     * 系统订单号
     */
    private String orderCode;

    /**
     * 仓库订单号
     */
    private String warehouseOrderCode;

    /**
     * 商品编码（来自明细表）
     */
    private String itemCode;

    /**
     * 海外仓SKU（来自明细表）
     */
    private String overseasWarehouseSku;

    /**
     * 数量（来自明细表）
     */
    private Integer qty;

    /**
     * 费用明细ID
     */
    private Long feeDetailId;

    /**
     * 费用类型（1=操作费, 2=尾程费）
     */
    private Integer feeType;

    /**
     * 费用名称
     */
    private String expenseTypeDictText;

    /**
     * 费用类型编码
     */
    private String expenseType;

    /**
     * 费用金额
     */
    private BigDecimal expenseAmount;

    /**
     * 费用单价
     */
    private BigDecimal unitPrice;

    /**
     * 币种
     */
    private String currencyCode;

    /**
     * 汇率
     */
    private BigDecimal currencyRate;

    /**
     * RMB金额
     */
    private BigDecimal rmbAmount;
}

