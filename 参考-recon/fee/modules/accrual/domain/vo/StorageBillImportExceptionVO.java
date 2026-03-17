package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Builder;
import lombok.Value;

/**
 * 导入异常详情
 */
@Value
@Builder
@Schema(description = "导入异常详情")
public class StorageBillImportExceptionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "导入记录ID")
    Long recordId;

    @Schema(description = "异常信息列表")
    List<String> exceptionMessages;
}

