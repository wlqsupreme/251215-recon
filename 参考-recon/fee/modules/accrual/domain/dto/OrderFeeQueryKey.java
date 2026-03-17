package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 订单费用查询键
 * 用于批量查询时的条件封装
 * 
 * @author tms
 * @since 2025-12-02
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderFeeQueryKey implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 业务单号（订单号）
     */
    private String businessCode;

    /**
     * 商品编码
     */
    private String itemCode;
}

