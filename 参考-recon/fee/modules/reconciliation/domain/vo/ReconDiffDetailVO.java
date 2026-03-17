package org.bsq.tms.fee.modules.reconciliation.domain.vo;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 
 * @description:  
 * @author: Awei
 * @date: 2025/12/22
 */
@Data
@Schema(description = "对账单差异明细查询字段")
public class ReconDiffDetailVO {

    @Schema(description = "ID", example = "1")
    private Long Id;

    @Schema(description = "对账单类型", example = "DIMENSION_DIFF")
    private String diffType;

    @Schema(description = "view表ID（用于批量查询时分组）", example = "123")
    private Long reconViewId;

    @Schema(description = "打标来源（0-系统打标，1-用户打标）", example = "1")
    private Integer tagSource;
}
