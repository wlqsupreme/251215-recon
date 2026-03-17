package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.Data;

import java.time.LocalDate;

@Data
public class FeeWaitingAccrualExportQueryRequest {

    /**
     * 计费开始日期
     */
    private LocalDate billingStartDate;

    /**
     * 计费结束日期
     */
    private LocalDate billingEndDate;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 业务单号
     */
    private String businessCode;

    /**
     * 订单类型
     */
    private String orderType;

    /**
     * 游标ID（用于游标分页）
     */
    @Hidden
    private Long lastId;

    /**
     * 分页大小（默认2000）
     */
    @Hidden
    private Integer pageSize = 2000;

}
