package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 费用项计算结果
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "费用项计算结果")
public class FeeItemResult {

    /**
     * 费用项名称：卸柜费、上架费、SKU标签费等
     */
    @Schema(description = "费用项名称", example = "卸柜费")
    private String feeItem;

    @Schema(description = "原币单价", example = "0.045")
    private BigDecimal unitPrice;

    /**
     * 金额（本币）
     */
    @Schema(description = "金额（本币）", example = "150.00")
    private BigDecimal amountLocal;

    /**
     * 金额（外币）
     */
    @Schema(description = "金额（外币）", example = "150.00")
    private BigDecimal amountForeign;

    /**
     * 币种（本币）
     */
    @Schema(description = "币种（本币）", example = "CNY")
    private String currencyLocal;

    /**
     * 币种（外币）
     */
    @Schema(description = "币种（外币）", example = "USD")
    private String currencyForeign;
}

