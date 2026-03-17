package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 仓库价卡杂费配置DTO
 *
 * @author TMS Team
 * @since 2025-10-24
 */
@Data
@Schema(description = "仓库价卡杂费配置DTO")
public class WarehousePrcExtraValueDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Schema(description = "费用类型 (出库费、自提附加费、自提加急、自发货额外标签)", required = true, example = "44")
    @NotBlank(message = "费用类型不能为空")
    private String extraCode;
    
    @Schema(description = "计费方式（票、件、KG）", required = true, example = "件")
    @NotBlank(message = "计费方式不能为空")
    private String billingUnit;
    
    @Schema(description = "价格", required = true, example = "9.19")
    @NotNull(message = "价格不能为空")
    private BigDecimal unitPrice;
    
    @Schema(description = "单位数量", required = true, example = "1")
    @NotNull(message = "单位数量不能为空")
    private BigDecimal unitNumber;
    
    @Schema(description = "额外服务（加急）", example = "6")
    private String serviceExtraCode;
    
    @Schema(description = "起始重量", example = "0")
    private BigDecimal beginWeight;
    
    @Schema(description = "截止重量", example = "999")
    private BigDecimal endWeight;

    @Schema(description = "起始件数", example = "0")
    private BigDecimal beginBoxNum;

    @Schema(description = "截止件数", example = "999")
    private BigDecimal endBoxNum;
    
    @Schema(description = "基值", example = "0")
    private BigDecimal baseValue;
    
    @Schema(description = "最低收费", example = "0")
    private BigDecimal minValue;
    
    @Schema(description = "最高收费", example = "1000")
    private BigDecimal maxValue;
    
    @Schema(description = "备注", example = "test")
    private String remark;
    
    @Schema(description = "重量尺寸列表")
    private List<WarehousePrcOverRuleConditionDTO> overRuleConditionList;
}

