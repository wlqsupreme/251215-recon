package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 费项分类计算结果
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "费项分类计算结果")
public class FeeCategoryResult {

    /**
     * 费项分类：入库费、仓租费、出库费
     */
    @Schema(description = "费项分类", example = "入库费")
    private String feeCategory;

    /**
     * 该分类下的费用项列表
     */
    @Schema(description = "费用项列表")
    private List<FeeItemResult> feeItems;

    /**
     * 该分类的小计（本币）
     */
    @Schema(description = "分类小计（本币）")
    private BigDecimal subtotalLocal;

    /**
     * 该分类的小计（外币）
     */
    @Schema(description = "分类小计（外币）")
    private BigDecimal subtotalForeign;
}

