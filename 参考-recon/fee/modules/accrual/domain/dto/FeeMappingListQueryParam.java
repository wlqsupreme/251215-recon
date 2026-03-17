package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 费用映射列表查询参数
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@Schema(description = "费用映射列表查询参数")
public class FeeMappingListQueryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 状态（启用状态）
     */
    @Schema(description = "状态 0禁用 1启用")
    private Integer status;

    /**
     * 服务商编码
     */
    @Schema(description = "服务商编码")
    private String spCode;

    /**
     * BSQ费用计提最小维度编码列表（费用分类）
     */
    @Schema(description = "BSQ费用计提最小维度编码列表")
    private List<String> bsqFeeCodeList;

    /**
     * BSQ财务分类最小维度编码列表（财务分类）
     */
    @Schema(description = "BSQ财务分类最小维度编码列表")
    private List<String> financeCategoryCodeList;

    /**
     * 页码（默认第1页）
     */
    @Schema(description = "页码", example = "1")
    private Integer pageNo = 1;

    /**
     * 每页大小（默认20条）
     */
    @Schema(description = "每页大小", example = "20")
    private Integer pageSize = 20;

    /**
     * 排序字段
     */
    @Schema(description = "排序字段", example = "updatedTime")
    private String column = "updatedTime";

    /**
     * 排序方式：asc-升序，desc-降序
     */
    @Schema(description = "排序方式", example = "desc", allowableValues = {"asc", "desc"})
    private String order = "desc";

    /**
     * 是否查询总数（默认true）
     * 导出场景设置为false可提高性能
     */
    @Schema(description = "是否查询总数", example = "true")
    private Boolean searchCount = true;
}

