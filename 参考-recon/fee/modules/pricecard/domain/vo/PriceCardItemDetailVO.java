package org.bsq.tms.fee.modules.pricecard.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 价卡费用项详情VO
 * 结构与编辑请求 WarehousePriceCardItemParam 保持高度一致，便于前端复用
 */
@Data
@Schema(description = "价卡费用项详情VO")
public class PriceCardItemDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    // ========== 与编辑请求一致的字段 ==========

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "费项分类", example = "inbound_fee")
    private String feeCategory;

    @Schema(description = "费用项", example = "unloading_fee")
    private String feeItem;

    @Schema(description = "入库属性：标准/退货", example = "standard")
    private String inboundAttr;

    @Schema(description = "国际运输方式：整柜/散货", example = "FCL")
    private String transportMode;

    @Schema(description = "入库方式：托盘/按箱", example = "pallet")
    private String inboundMode;

    @Schema(description = "库存类型：良品/不良品", example = "good")
    private String inventoryType;

    @Schema(description = "派送方式：快递/卡派", example = "express")
    private String deliveryMode;

    @Schema(description = "订单属性：to C/to B/销毁", example = "to_c")
    private String orderAttr;

    @Schema(description = "收费金额1", example = "20.00")
    private BigDecimal chargedAmount1;

    @Schema(description = "计费单位1", example = "/柜")
    private String billingUnit1;

    @Schema(description = "收费金额2", example = "0.3")
    private BigDecimal chargedAmount2;

    @Schema(description = "计费单位2", example = "/箱")
    private String billingUnit2;

    @Schema(description = "封顶费", example = "500.00")
    private BigDecimal maxCharge;

    @Schema(description = "是否参与分仓分渠道：0-否，1-是", example = "0")
    private Integer participateAllocation;

    @Schema(description = "计费条件列表（结构化数据）")
    private List<PriceCardItemConditionVO> conditions;

    @Schema(description = "计算公式", example = "price * quantity")
    private String calculationFormula;

    // ========== 审计信息 ==========

    @Schema(description = "创建时间", example = "2025-10-02 10:00:09")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdTime;

    @Schema(description = "创建人", example = "Yami Yan颜依依")
    private String createdBy;

    @Schema(description = "更新时间", example = "2025-10-02 10:00:09")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updatedTime;

    @Schema(description = "更新人", example = "Yami Yan颜依依")
    private String updatedBy;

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

