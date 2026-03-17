package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.constant.StorageBillImportSwaggerExamples;

/**
 * 用户配置项保存请求
 */
@Data
@Schema(description = "仓租/账单导入配置项保存参数", example = StorageBillImportSwaggerExamples.CONFIG_ITEM_EXAMPLE)
public class StorageBillImportUserConfigItemSaveRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "宽表字段不能为空")
    @Schema(description = "账单宽表字段编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dbField;

    @Schema(description = "账单宽表字段中文名")
    private String displayName;

    @Schema(description = "服务商账单表头", example = "[\"金额\",\"币种\"]")
    private List<String> vendorHeaderList;

    @Schema(description = "映射方式：MAPPING/FIXED/ROW_TO_COLUMN/SPLIT")
    private StorageBillImportEnums.MappingMode mappingMode;

    @Schema(description = "内容（固定值/分拆表达式等）", example = "CNY")
    private String content;

    @Schema(description = "字段值类型", example = "DECIMAL")
    private String valueType;

    @Schema(description = "是否必填", example = "true")
    private Boolean required;

    @Schema(description = "排序字段", example = "1")
    private Integer sort;

}

