package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 服务商数据转换结果
 */
@Data
@Schema(description = "服务商数据转换结果")
public class StorageVendorConvertResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "成功转换的导入记录数量")
    private int convertedRecordCount;

    @Schema(description = "成功转换的用户配置数量")
    private int convertedConfigCount;

    @Schema(description = "跳过的导入记录")
    private List<StorageVendorConvertSkippedRecord> skippedRecords = new ArrayList<>();

    @Schema(description = "跳过的用户配置")
    private List<StorageVendorConvertSkippedConfig> skippedConfigs = new ArrayList<>();
}


