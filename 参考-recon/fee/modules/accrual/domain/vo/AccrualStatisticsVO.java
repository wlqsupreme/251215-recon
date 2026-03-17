package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 费用计提统计信息VO
 */
@Data
@Schema(description = "费用计提统计信息")
public class AccrualStatisticsVO {

    @Schema(description = "总数量", example = "100")
    private Integer totalQuantity;

    @Schema(description = "总金额", example = "12345.67")
    private BigDecimal totalAmount;

    @Schema(description = "订单数量总计", example = "50")
    private Integer totalOrderQuantity;

    public AccrualStatisticsVO() {
        this.totalQuantity = 0;
        this.totalAmount = BigDecimal.ZERO;
        this.totalOrderQuantity = 0;
    }

    public AccrualStatisticsVO(Integer totalQuantity, BigDecimal totalAmount, Integer totalOrderQuantity) {
        this.totalQuantity = totalQuantity != null ? totalQuantity : 0;
        this.totalAmount = totalAmount != null ? totalAmount : BigDecimal.ZERO;
        this.totalOrderQuantity = totalOrderQuantity != null ? totalOrderQuantity : 0;
    }
}
