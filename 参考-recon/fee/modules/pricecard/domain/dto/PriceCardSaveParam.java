package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 价卡保存/更新请求DTO
 */
@Data
@Schema(description = "价卡保存/更新请求")
public class PriceCardSaveParam {

    /**
     * 主键ID（编辑时必传）
     */
    @Schema(description = "主键ID（编辑时必传）")
    private Long id;

    /**
     * 价卡名称
     */
    @Schema(description = "价卡名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "美国仓库价卡")
    @NotBlank(message = "价卡名称不能为空")
    private String priceCardName;

    /**
     * 价卡类型：仓库价卡/TOB价卡
     */
    @Schema(hidden = true)
    private String cardType;

    /**
     * 国家二字码
     */
    @Schema(description = "国家二字码", requiredMode = Schema.RequiredMode.REQUIRED, example = "US")
    @NotBlank(message = "请选择国家")
    private String countryCode;

    /**
     * 币种
     */
    @Schema(description = "币种", requiredMode = Schema.RequiredMode.REQUIRED, example = "USD")
    private String currency;

    /**
     * 关联仓库/服务商ID列表
     */
    @Schema(description = "关联仓库/服务商ID列表", example = "[1, 2, 3]")
    private List<Long> referenceIds = new ArrayList<>();

    @Schema(description = "OSS文件路径")
    private String ossFilePath;

    @Schema(description = "原始文件名")
    private String originFileName;

    @Schema(description = "价卡ID", hidden = true)
    private Long priceCardId;
}

