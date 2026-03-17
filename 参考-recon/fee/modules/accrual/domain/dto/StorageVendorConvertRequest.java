package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

/**
 * 服务商数据转换请求
 */
@Data
@Schema(description = "服务商数据转换请求参数")
public class StorageVendorConvertRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 过滤导入类型，空则全量处理（BILL/RENT）
     */
    @Schema(description = "导入类型过滤（BILL/RENT），空则全量")
    private StorageBillImportEnums.Type importType;

    /**
     * 只处理指定的服务商编码（易仓或倍思奇编码均可），空则全量
     */
    @Schema(description = "服务商编码过滤，支持易仓或倍思奇编码，空则全量")
    private List<String> vendorCodes;

    /**
     * 是否仅检查不写库
     */
    @Schema(description = "是否仅校验不落库，默认false")
    private Boolean dryRun;
}


