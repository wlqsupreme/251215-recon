package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 仓库价卡添加配置请求DTO
 *
 * @author TMS Team
 * @since 2025-10-24
 */
@Data
@Schema(description = "仓库价卡添加配置请求DTO")
public class WarehousePrcAddRequestDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    
    @Schema(description = "仓库code", required = true, example = "44")
    @NotBlank(message = "仓库code不能为空")
    private String warehouseCode;

    @Schema(description = "币种", required = true, example = "USD")
    @NotBlank(message = "币种不能为空")
    private String currencyCode;

    @Schema(description = "尺寸重量单位（1-公制(cm|kg) 2-英制(in|lb)）", required = true, example = "1")
    @NotNull(message = "尺寸重量单位不能为空")
    private Integer weightSizeUnit;

    @Schema(description = "价格生效时间", required = true, example = "2025-10-15 20:32:04")
    @NotBlank(message = "价格生效时间不能为空")
    private String beginTime;

    @Schema(description = "价格失效时间", required = true, example = "2025-11-15 20:32:04")
    @NotBlank(message = "价格失效时间不能为空")
    private String endTime;
    
    @Schema(description = "备注", example = "test")
    @NotBlank(message = "备注不能为空")
    private String remark;
    
    @Schema(description = "杂费配置列表", required = true)
    @NotEmpty(message = "杂费配置列表不能为空")
    @Valid
    private List<WarehousePrcExtraValueDTO> extraValueList;

    /**
     * 仓库ID
     */
    private Long warehouseId;


    /**
     * 价卡ID
     */
    private Long priceCardId;
}

