package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 仓库价卡费用项批量编辑请求DTO
 */
@Data
@Schema(description = "仓库价卡费用项批量编辑请求")
public class WarehousePriceCardItemBatchEditParam {

    /**
     * 价卡ID
     */
    @Schema(description = "价卡ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "价卡ID不能为空")
    private Long priceCardId;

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
    @NotBlank(message = "请选择币种")
    private String currency;

    /**
     * 关联仓库/服务商ID列表
     */
    @Schema(description = "关联仓库/服务商ID列表", example = "[1, 2, 3]")
    private List<Long> referenceIds;

    /**
     * 费用项明细列表
     */
    @Schema(description = "费用项明细列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<WarehousePriceCardItemParam> items;

    /**
     * 仓库价卡费用项明细
     */
    @Data
    @Schema(description = "仓库价卡费用项明细")
    public static class WarehousePriceCardItemParam {

        /**
         * 主键ID（编辑时必传，新增时不传）
         */
        @Schema(description = "主键ID（编辑时必传，新增时不传）", example = "1")
        private Long id;

        /**
         * 费项分类：入库费/仓租费/出库费
         */
        @Schema(description = "费项分类", requiredMode = Schema.RequiredMode.REQUIRED, allowableValues = {"inbound_fee", "storage_fee", "outbound_fee"}, example = "inbound_fee")
        @NotBlank(message = "费项分类不能为空")
        private String feeCategory;

        /**
         * 费用项
         */
        @Schema(description = "费用项", requiredMode = Schema.RequiredMode.REQUIRED, example = "unloading_fee")
        @NotBlank(message = "费用项不能为空")
        private String feeItem;

        /**
         * 入库属性：标准/退货
         */
        @Schema(description = "入库属性", allowableValues = {"standard", "return"}, example = "standard")
        private String inboundAttr;

        /**
         * 国际运输方式：整柜/散货
         */
        @Schema(description = "国际运输方式", allowableValues = {"FCL", "LCL"}, example = "FCL")
        private String transportMode;

        /**
         * 入库方式：托盘/按箱
         */
        @Schema(description = "入库方式", allowableValues = {"pallet", "by_box"}, example = "pallet")
        private String inboundMode;

        /**
         * 库存类型：良品/不良品
         */
        @Schema(description = "库存类型", allowableValues = {"good", "defective"}, example = "good")
        private String inventoryType;

        /**
         * 派送方式：快递/卡派
         */
        @Schema(description = "派送方式", allowableValues = {"express", "truck"}, example = "express")
        private String deliveryMode;

        /**
         * 订单属性：to C/to B/销毁
         */
        @Schema(description = "订单属性", allowableValues = {"to_c", "to_b", "disposal"}, example = "to_c")
        private String orderAttr;

        /**
         * 收费金额1
         */
        @Schema(description = "收费金额1", example = "20.00")
        private BigDecimal chargedAmount1;

        /**
         * 计费单位1
         */
        @Schema(description = "计费单位1", requiredMode = Schema.RequiredMode.REQUIRED, example = "/柜")
        @NotBlank(message = "计费单位1不能为空")
        private String billingUnit1;

        /**
         * 收费金额2
         */
        @Schema(description = "收费金额2", example = "0.3")
        private BigDecimal chargedAmount2;

        /**
         * 计费单位2
         */
        @Schema(description = "计费单位2", requiredMode = Schema.RequiredMode.REQUIRED, example = "/箱")
        @NotBlank(message = "计费单位2不能为空")
        private String billingUnit2;

        /**
         * 封顶费
         */
        @Schema(description = "封顶费", example = "500.00")
        private BigDecimal maxCharge;

        /**
         * 是否参与分仓分渠道：0-否，1-是
         */
        @Schema(description = "是否参与分仓分渠道", allowableValues = {"0", "1"}, example = "0")
        private Integer participateAllocation;

        /**
         * 计费条件列表
         */
        @Schema(description = "计费条件列表")
        private List<WarehousePriceCardItemConditionParam> conditions = new ArrayList<>();
    }

    @Data
    @Schema(description = "仓库价卡费用项计费条件")
    public static class WarehousePriceCardItemConditionParam {
        /**
         * 条件编码（英文变量名）
         */
        @Schema(description = "条件编码（英文变量名）", example = "skuCounts")
        private String conditionCode;

        /**
         * 条件中文名称
         */
        @Schema(description = "条件中文名称", example = "SKU件数")
        private String conditionNameCn;

        /**
         * 条件表达式(原始值)
         */
        @Schema(description = "条件表达式(原始值)", example = "超出500部分")
        private String conditionExpressionName;
    }
}

