package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Data;
import lombok.Value;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;


/**
 * 导入配置下载响应
 */
@Value
@Builder
@Schema(description = "导入/对账下载配置响应")
public class StorageBillImportConfigDownloadVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "文件名")
    String fileName;

    @Schema(description = "配置类型")
    StorageBillImportEnums.Type configType;

    @Schema(description = "服务商编码")
    String vendorCode;

    @Schema(description = "服务商名称")
    String vendorName;

    @Schema(description = "Sheet名称")
    String sheetName;

    @Schema(description = "配置项列表")
    List<StorageBillImportUserConfigItemSaveRequest> configItems;

    @Schema(description = "是否使用默认配置")
    Boolean usingDefault;

    /**
     * 维度下拉选项；统一使用 code/name（不使用 label/value）
     */
    @Schema(description = "对账维度选项")
    public static record DimensionOptionVO(
            @Schema(description = "编码", example = "US-WH-01")
            String code,

            @Schema(description = "名称", example = "美国仓-01")
            String name
    ) {
    }

    /**
     * 对账差异标记（占位）
     */
    @Schema(description = "对账差异标记")
    public static record ReconDiffFlagVO(
            @Schema(description = "视角：bill/accrual", example = "bill")
            ReconPerspective perspective,

            @Schema(description = "行ID", example = "123")
            Long id,

            @Schema(description = "差异标签ID，逗号分隔", example = "12,15,18")
            String diffFlag
    ) {
    }

    /**
     * 对账备注
     */
    @Schema(description = "对账备注")
    public static record ReconNoteVO(
            @Schema(description = "行ID", example = "123")
            Long id,

            @Schema(description = "视角：bill/accrual", example = "bill")
            ReconPerspective perspective,

            @Schema(description = "备注信息", example = "请应付确认")
            String note,

            @Schema(description = "最后修改人（飞书用户ID）", example = "ou_xxx")
            String updatedBy,

            @Schema(description = "最后修改时间", example = "2025-12-16 20:17:57")
            java.time.LocalDateTime updatedTime
    ) {
    }

    /**
     * 对账列表行 VO（账单/计提复用）
     */
    @Data
    @Schema(description = "对账列表行")
    public static class ReconRowVO implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @Schema(description = "主键ID")
        private Long id;

        @Schema(description = "视角：bill|accrual")
        private ReconPerspective perspective;

        @Schema(description = "服务商简称")
        private String providerShortName;

        @JsonFormat(pattern = "yyyy-MM-dd")
        @Schema(description = "计费日期")
        private LocalDate billingDate;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "计提时间，仅计提视角展示")
        private LocalDateTime accrualTime;

        @Schema(description = "仓库名称，仅账单视角展示")
        private String warehouseName;

        @Schema(description = "邮编，仅账单视角展示")
        private String postalCode;

        @Schema(description = "对账单号")
        private String reconBillNo;

        @Schema(description = "承运商名称")
        private String carrier;

        @Schema(description = "item，与计提 item_code 对应")
        private String item;

        @Schema(description = "平台单号")
        private String platformOrderNo;

        @Schema(description = "出库单号")
        private String outboundOrderNo;

        @Schema(description = "参考单号")
        private String referenceOrderNo;

        @Schema(description = "海外仓单号")
        private String overseasOrderNo;

        @Schema(description = "ISA号")
        private String isaNo;

        @Schema(description = "ARN号")
        private String trackingNo;

        @Schema(description = "差异标记")
        private String diffFlag;

        @Schema(description = "备注/说明")
        private String note;

        @Schema(description = "数量-账单")
        private BigDecimal qtyBill;

        @Schema(description = "数量-计提")
        private BigDecimal qtyAccrual;

        @Schema(description = "数量差异")
        private BigDecimal qtyDiff;

        @Schema(description = "箱数-账单")
        private BigDecimal boxBill;

        @Schema(description = "箱数-计提")
        private BigDecimal boxAccrual;

        @Schema(description = "箱数差异")
        private BigDecimal boxDiff;

        @Schema(description = "SKU数-账单")
        private BigDecimal skuBill;

        @Schema(description = "SKU数-计提")
        private BigDecimal skuAccrual;

        @Schema(description = "SKU差异")
        private BigDecimal skuDiff;

        @Schema(description = "长-账单")
        private BigDecimal lengthBill;

        @Schema(description = "长-计提")
        private BigDecimal lengthAccrual;

        @Schema(description = "长差异")
        private BigDecimal lengthDiff;

        @Schema(description = "长度单位：cm|inch")
        private String lengthUnitType;

        @Schema(description = "宽-账单")
        private BigDecimal widthBill;

        @Schema(description = "宽-计提")
        private BigDecimal widthAccrual;

        @Schema(description = "宽差异")
        private BigDecimal widthDiff;

        @Schema(description = "宽度单位：cm|inch")
        private String widthUnitType;

        @Schema(description = "高-账单")
        private BigDecimal heightBill;

        @Schema(description = "高-计提")
        private BigDecimal heightAccrual;

        @Schema(description = "高差异")
        private BigDecimal heightDiff;

        @Schema(description = "高度单位：cm|inch")
        private String heightUnitType;

        @Schema(description = "体积-账单")
        private BigDecimal volumeBill;

        @Schema(description = "体积-计提")
        private BigDecimal volumeAccrual;

        @Schema(description = "体积差异")
        private BigDecimal volumeDiff;

        @Schema(description = "体积单位：cm3|inch3")
        private String volumeUnitType;

        @Schema(description = "重量-账单")
        private BigDecimal weightBill;

        @Schema(description = "重量-计提")
        private BigDecimal weightAccrual;

        @Schema(description = "重量差异")
        private BigDecimal weightDiff;

        @Schema(description = "重量单位：kg|lbs")
        private String weightUnitType;

        @Schema(description = "单价-账单")
        private BigDecimal unitPriceBill;

        @Schema(description = "单价-计提")
        private BigDecimal unitPriceAccrual;

        @Schema(description = "单价差异")
        private BigDecimal unitPriceDiff;

        @Schema(description = "金额-账单")
        private BigDecimal amountBill;

        @Schema(description = "金额-计提")
        private BigDecimal amountAccrual;

        @Schema(description = "金额差异")
        private BigDecimal amountDiff;

        @Schema(description = "账单币种")
        private String billCurrency;

        @Schema(description = "计提币种")
        private String accrualCurrency;

        @Schema(description = "费用大类")
        private String feeCategory;

        @Schema(description = "费用中类")
        private String feeSubCategory;

        @Schema(description = "费用维度")
        private String feeDimension;

        @Schema(description = "费用类型，仅账单侧展示")
        private String feeTypeBill;

        @Schema(description = "费用名称，仅账单侧展示")
        private String feeNameBill;

        @Schema(description = "分区-账单")
        private String zoneBill;

        @Schema(description = "分区-计提")
        private String zoneAccrual;

        @Schema(description = "收件国家")
        private String recipientCountry;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "下单时间")
        private LocalDateTime orderTime;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "预计提货时间")
        private LocalDateTime estimatedPickupTime;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "发货时间")
        private LocalDateTime shippingTime;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "海外出库时间")
        private LocalDateTime overseasOutboundTime;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "签收时间")
        private LocalDateTime receiptTime;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "创建时间")
        private LocalDateTime createdTime;

        @Schema(description = "创建人")
        private String createdBy;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @Schema(description = "更新时间")
        private LocalDateTime updatedTime;

        @Schema(description = "更新人")
        private String updatedBy;
    }
}


