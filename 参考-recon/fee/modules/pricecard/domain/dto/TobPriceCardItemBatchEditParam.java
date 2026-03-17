package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCardItemDetailVO;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * ToB价卡费用项批量编辑请求DTO
 */
@Data
@Schema(description = "ToB价卡费用项批量编辑请求")
public class TobPriceCardItemBatchEditParam {

    /**
     * 价卡ID
     */
    @Schema(description = "价卡ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "价卡ID不能为空")
    private Long priceCardId;

    /**
     * 价卡名称
     */
    @Schema(description = "价卡名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "美国ToB价卡")
    @NotBlank(message = "价卡名称不能为空")
    @Size(min = 3, message = "价卡名称至少3个字符")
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
     * 关联服务商ID列表
     */
    @Schema(description = "关联服务商ID列表", example = "[1, 2, 3]")
    private List<Long> referenceIds;

    /**
     * 费用项明细列表
     */
    @Schema(description = "费用项明细列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "费用项明细列表不能为空")
    private List<TobPriceCardItemParam> items;

    /**
     * ToB价卡费用项明细
     */
    @Data
    @Schema(description = "ToB价卡费用项明细")
    public static class TobPriceCardItemParam {

        /**
         * 主键ID（编辑时必传，新增时不传）
         */
        @Schema(description = "主键ID（编辑时必传，新增时不传）", example = "1")
        private Long id;

        /**
         * 起始仓FC code
         */
        @Schema(description = "起始仓FC code", requiredMode = Schema.RequiredMode.REQUIRED, example = "FC001")
        @NotBlank(message = "起始仓FC code不能为空")
        private String originFcCode;

        /**
         * 目的仓FC code
         */
        @Schema(description = "目的仓FC code", requiredMode = Schema.RequiredMode.REQUIRED, example = "FC002")
        @NotBlank(message = "目的仓FC code不能为空")
        private String destFcCode;

        /**
         * 运输方式：快递/卡派/卡派_搬仓
         */
        @Schema(description = "运输方式", requiredMode = Schema.RequiredMode.REQUIRED, 
                allowableValues = {"express", "truck", "truck_relocation"}, example = "express")
        @NotBlank(message = "运输方式不能为空")
        private String deliveryMode;

        /**
         * 发货模式：按车/按托
         */
        @Schema(description = "发货模式", allowableValues = {"by_truck", "by_pallet"}, example = "by_pallet")
        private String shippingMode;

        /**
         * 托盘类型：标准托盘/超长托盘
         */
        @Schema(description = "托盘类型", allowableValues = {"standard", "oversize"}, example = "standard")
        private String palletType;

        /**
         * 数量范围
         */
        @Schema(description = "数量范围", example = "0<数量≤100")
        private String quantityRange;

        /**
         * 价格
         */
        @Schema(description = "价格", requiredMode = Schema.RequiredMode.REQUIRED, example = "150.50")
        @NotNull(message = "价格不能为空")
        private BigDecimal price;

        /**
         * 单位：/车/托
         */
        @Schema(description = "单位", requiredMode = Schema.RequiredMode.REQUIRED, 
                allowableValues = {"/车", "/托"}, example = "/托")
        @NotBlank(message = "单位不能为空")
        private String unit;

        /**
         * 生效日期
         */
        @Schema(description = "生效日期", requiredMode = Schema.RequiredMode.REQUIRED, example = "2025-01-01")
        @NotBlank(message = "生效日期不能为空")
        private String effectiveDate;

        /**
         * 币种
         */
        @Schema(description = "币种", requiredMode = Schema.RequiredMode.REQUIRED, example = "USD")
        @NotBlank(message = "请选择币种")
        private String currency;

        @Schema(description = "计费条件列表（结构化数据）")
        private List<PriceCardItemDetailVO.PriceCardItemConditionVO> conditions;

    }

    /**
     * 价卡费用项计费条件VO
     */
    @Data
    @Schema(description = "价卡费用项计费条件")
    public static class PriceCardItemConditionVO implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "条件编码（英文变量名）", example = "skuCounts")
        private String conditionCode;

        @Schema(description = "条件中文名称", example = "SKU件数")
        private String conditionNameCn;

        @Schema(description = "条件表达式(原始值)", example = "超出500部分")
        private String conditionExpressionName;

        @Schema(description = "条件表达式参数json", example = "{\"threshold\":500}")
        private String conditionParam;
    }
}
