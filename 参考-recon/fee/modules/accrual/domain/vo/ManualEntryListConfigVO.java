package org.bsq.tms.fee.modules.accrual.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 列表字段配置VO
 */
@Data
@Builder
@Schema(description = "费用补录列表字段配置")
public class ManualEntryListConfigVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID", example = "1001")
    private Long configId;

    @Schema(description = "模版名称", example = "默认模版")
    private String templateName;

    @Schema(description = "字段列表，保持顺序")
    private List<String> columns;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    @Schema(description = "排序字段")
    private List<SortFieldVO> sortFields;

    @Schema(description = "是否默认模版", example = "false")
    private Boolean defaultFlag;

    public static ManualEntryListConfigVO empty() {
        return ManualEntryListConfigVO.builder()
                .columns(Collections.emptyList())
                .sortFields(Collections.emptyList())
                .defaultFlag(Boolean.FALSE)
                .build();
    }

    @Data
    @Builder
    @Schema(description = "排序字段")
    public static class SortFieldVO implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @Schema(description = "字段名称", example = "createdTime")
        private String field;

        @Schema(description = "排序方向", example = "DESC")
        private String direction;
    }
}

