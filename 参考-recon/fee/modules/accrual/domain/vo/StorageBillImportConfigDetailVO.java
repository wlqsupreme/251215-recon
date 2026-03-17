package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Builder;
import lombok.Value;
import org.bsq.tms.fee.modules.accrual.domain.constant.StorageBillImportSwaggerExamples;

/**
 * 用户配置详情响应
 */
@Value
@Builder
@Schema(description = "仓租/账单导入配置详情", example = StorageBillImportSwaggerExamples.CONFIG_DETAIL_EXAMPLE)
public class StorageBillImportConfigDetailVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "默认配置")
    StorageBillImportUserConfigVO defaultConfig;

    @Schema(description = "匹配条件的配置列表")
    List<StorageBillImportUserConfigVO> userConfigs;
}

