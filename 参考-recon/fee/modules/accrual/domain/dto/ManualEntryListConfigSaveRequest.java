package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 列表字段配置保存请求
 */
@Data
@Schema(description = "费用补录列表字段配置保存请求")
public class ManualEntryListConfigSaveRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID，存在则更新", example = "1001")
    private Long configId;

    @NotBlank(message = "模版名称不能为空")
    @Size(max = 128, message = "模版名称长度不能超过128")
    @Schema(description = "模版名称", example = "默认模版")
    private String templateName;

    @NotEmpty(message = "字段配置不能为空")
    @Schema(description = "列表展示字段，保持顺序", example = "[\"entryNo\",\"billingDate\"]")
    private List<@NotBlank(message = "字段名称不能为空") String> columns;

    @Valid
    @Schema(description = "排序字段配置", example = "[{\"field\":\"createdTime\",\"direction\":\"DESC\"}]")
    private List<SortField> sortFields;

    @Schema(description = "是否保存为默认模版", example = "true")
    private Boolean defaultFlag;

    @Data
    @Schema(description = "排序字段配置")
    public static class SortField implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @NotBlank(message = "排序字段不能为空")
        @Schema(description = "字段名称", example = "createdTime")
        private String field;

        @NotBlank(message = "排序方向不能为空")
        @Schema(description = "排序方向，仅支持 ASC 或 DESC", example = "DESC")
        private String direction;
    }
}

