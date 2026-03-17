package org.bsq.tms.fee.modules.pricecard.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 价卡费用项VO（统一返回所有字段，兼容仓库价卡和TOB价卡）
 */
@Data
@Schema(description = "价卡费用项VO")
public class PriceCardItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "费用项ID", example = "1")
    private Long id;

    @Schema(description = "序号", example = "1")
    private Integer sequence;

    @Schema(description = "费项分类", example = "入库费")
    private String feeCategory;

    @Schema(description = "费用项", example = "入库费")
    private String feeItem;

    @Schema(description = "附加条件（格式化后）", example = "入库属性: 标准; 国际运输方式: 整柜")
    private String conditions;

    @Schema(description = "计费条件（格式化后）", example = "柜型: 40 HQ")
    private String billingCondition;

    @Schema(description = "收费金额1（格式化后）", example = "90 /柜")
    private String chargeAmount1;

    @Schema(description = "收费金额2（格式化后）", example = "")
    private String chargeAmount2;

    @Schema(description = "封顶费", example = "900")
    private String capAmount;

    @Schema(description = "参与分仓分账渠道测算", example = "否")
    private String participateInCalculation;

    // ========== 以下是原始字段（全部返回，便于后续扩展）==========

    // 仓库价卡专用字段
    @Schema(description = "入库属性：标准/退货", example = "标准")
    private String inboundAttr;

    @Schema(description = "国际运输方式：整柜/散货", example = "整柜")
    private String transportMode;

    @Schema(description = "入库方式：托盘/按箱", example = "托盘")
    private String inboundMode;

    @Schema(description = "库存类型：良品/不良品", example = "良品")
    private String inventoryType;

    @Schema(description = "派送方式：快递/卡派", example = "快递")
    private String deliveryMode;

    @Schema(description = "订单属性：to C/to B/销毁", example = "to C")
    private String orderAttr;

    @Schema(description = "计算公式", example = "price * quantity")
    private String calculationFormula;

    // TOB价卡专用字段
    /**
     * 起始仓 FC code
     */
    @Schema(description = "起始仓FC code", example = "FC001")
    private String originFcCode;

    /**
     * 目的仓 FC code
     */
    @Schema(description = "目的仓FC code", example = "FC001")
    private String destFcCode;

    @Schema(description = "发货模式：按车/按托", example = "按车")
    private String shippingMode;

    @Schema(description = "托盘类型：标准托盘/超长托盘", example = "标准托盘")
    private String palletType;

    @Schema(description = "数量范围", example = "1-100")
    private String quantityRange;

    // 通用字段
    @Schema(description = "价格", example = "90.00")
    private BigDecimal price;

    @Schema(description = "币种", example = "USD")
    private String currency;

    @Schema(description = "单位", example = "柜")
    private String unit;

    @Schema(description = "生效日期", example = "2025-01-01")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date effectiveDate;

    @Schema(description = "失效日期", example = "2025-12-31")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date expiryDate;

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
}

