package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Builder;
import lombok.Value;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.constant.StorageBillImportSwaggerExamples;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;

/**
 * 用户配置响应
 */
@Value
@Builder
@Schema(description = "仓租/账单导入用户配置数据")
public class StorageBillImportUserConfigVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID")
    Long id;

    @Schema(description = "配置类型")
    StorageBillImportEnums.Type configType;

    @Schema(description = "服务商编码")
    String vendorCode;

    @Schema(description = "服务商名称")
    String vendorName;

    @Schema(description = "Sheet名称")
    String sheetName;

    @Schema(description = "配置项数组", example = StorageBillImportSwaggerExamples.CONFIG_ITEMS_EXAMPLE)
    List<StorageBillImportUserConfigItemSaveRequest> configItems;

}

