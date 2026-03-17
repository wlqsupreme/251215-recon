package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 费用映射导出参数
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@Schema(description = "费用映射导出参数")
public class FeeMappingExportParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "查询条件：状态", example = "1")
    private Integer status;

    @Schema(description = "查询条件：服务商code")
    private String spCode;

    @Schema(description = "查询条件：BSQ费用计提最小维度编码列表")
    private List<String> bsqFeeCodeList;

    @Schema(description = "查询条件：BSQ财务分类最小维度编码列表")
    private List<String> financeCategoryCodeList;
}

