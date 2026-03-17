package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 2B价卡试算请求
 *
 * @author system
 * @since 2025-10-14
 */
@Data
@Schema(description = "2B价卡试算请求")
public class TobPriceCalculateRequest {

    /**
     * 起始仓FC code
     */
    @NotBlank(message = "起始仓FC code不能为空")
    @Schema(description = "起始仓FC code", example = "232333", required = true)
    private String originFcCode;

    /**
     * 目的仓FC code
     */
    @NotBlank(message = "目的仓FC code不能为空")
    @Schema(description = "目的仓FC code", example = "232334", required = true)
    private String destinationFcCode;

    /**
     * 数量
     */
    @NotNull(message = "数量不能为空")
    @Schema(description = "数量", example = "10", required = true)
    private Double quantity;

    /**
     * 提货日期
     */
    @NotNull(message = "提货日期不能为空")
    @Schema(description = "提货日期", example = "2025-08-09", required = true)
    private LocalDate pickupDate;

    /**
     * 运输方式：卡派、路合
     */
    @NotBlank(message = "运输方式不能为空")
    @Schema(description = "运输方式：卡派、路合", example = "卡派", required = true)
    private String transportMethod;

    /**
     * 发货模式：按车、按托
     */
    @NotBlank(message = "发货模式不能为空")
    @Schema(description = "发货模式：按车、按托", example = "按托", required = true)
    private String shippingMode;

    /**
     * 托盘类型：标准托盘、超长托盘（仅当发货模式为"按托"时需要）
     */
    @Schema(description = "托盘类型：标准托盘、超长托盘", example = "标准托盘")
    private String palletType;

    private Double trunkQuantity;
}

