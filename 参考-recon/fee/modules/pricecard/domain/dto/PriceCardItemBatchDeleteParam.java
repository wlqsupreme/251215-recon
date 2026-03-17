package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * @author: William
 * @description:
 * @date: 2025/12/24
 */
@Data
public class PriceCardItemBatchDeleteParam {

    @Schema(description = "价卡IDList", requiredMode = Schema.RequiredMode.REQUIRED, example = "[1,2]")
    @NotEmpty(message = "价卡id不能为空")
    private List<Long> ids;
}
