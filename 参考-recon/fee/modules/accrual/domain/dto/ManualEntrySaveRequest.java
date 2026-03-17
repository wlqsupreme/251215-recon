package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 新建/编辑费用补录单请求
 */
@Data
@Schema(description = "新建或编辑费用补录单请求")
public class ManualEntrySaveRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "补录单ID，新增为空，编辑时必填", example = "1001")
    private Long entryId;

    @NotNull
    @Schema(description = "计费日期", example = "2025-01-12")
    private LocalDate billingDate;

    @NotBlank
    @Schema(description = "所属年月，格式：YYYYMM", example = "202501")
    private String accrualMonth;

    @NotBlank
    @Schema(description = "仓库代码", example = "SZ01")
    private String warehouseCode;

    @NotBlank
    @Schema(description = "国家编码", example = "US")
    private String country;

    @NotBlank
    @Schema(description = "币种", example = "USD")
    private String currency;

    @NotBlank
    @Schema(description = "销售渠道编码", example = "AMAZON")
    private String channel;

    @Schema(description = "店铺编码", example = "STORE001")
    private String storeCode;

    @Schema(description = "业务类型", example = "BIZ")
    @NotEmpty
    private List<String> bizTypeList;

    @Schema(description = "一级业务类型", example = "BIZ_L1")
    private String bizTypeLevel1;

    @Schema(description = "二级业务类型", example = "BIZ_L2")
    private String bizTypeLevel2;

    @Schema(description = "三级业务类型", example = "BIZ_L3")
    private String bizTypeLevel3;

    @Schema(description = "系统出库单号", example = "CK202501010001")
    private String systemOutboundNo;

    @Schema(description = "海外仓单号", example = "HW202501010001")
    private String overseasOrderNo;

    @Schema(description = "平台订单号", example = "PF202501010001")
    private String platformOrderNo;

    @Schema(description = "isa号", example = "PF202501010001")
    private String isa;

    @Schema(description = "业务单号或备注", example = "BIZ202501010001")
    private String bizDocNo;

    @NotEmpty
    @Schema(description = "补录明细列表")
    private List<ManualEntryDetail> details;

    @Data
    @Schema(description = "补录明细")
    public static class ManualEntryDetail implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        @Schema(description = "明细ID，编辑时传入")
        private Long detailId;

        @Schema(description = "海外仓SKU", example = "SKU001")
        private String overseasSku;

        @Schema(description = "ITEM编码", example = "ITEM001")
        private String itemCode;

        @Schema(description = "Model", example = "MODEL001")
        private String model;

        @NotBlank
        @Schema(description = "费用类型一级编码", example = "FEE_L1")
        private String feeTypeLevel1;

        @Schema(description = "费用类型二级编码", example = "FEE_L2")
        private String feeTypeLevel2;

        @NotBlank
        @Schema(description = "费用类型三级编码（最小费用项）", example = "FEE_L3")
        private String feeTypeLevel3;

        @NotNull
        @Schema(description = "计费数量", example = "10")
        private BigDecimal quantity;

        @NotBlank
        @Schema(description = "计费单位", example = "件")
        private String unit;

        @NotNull
        @Schema(description = "费用单价", example = "12.3456")
        private BigDecimal unitPrice;

        @Schema(description = "费用总价", example = "123.4560")
        private BigDecimal amount;

        @Schema(description = "备注", example = "补录仓储差额")
        private String remark;

        @Schema(description = "附件列表")
        private List<ManualEntryAttachment> attachments;
    }

    @Data
    @Schema(description = "补录明细附件")
    public static class ManualEntryAttachment implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        @Schema(description = "附件ID，编辑时传入")
        private Long attachmentId;

        @NotBlank
        @Schema(description = "文件名", example = "invoice.pdf")
        private String fileName;

        @NotBlank
        @Schema(description = "文件URL或Key", example = "https://oss.xxx/xxx.pdf")
        private String fileUrl;

        @Schema(description = "文件类型", example = "pdf")
        private String fileType;

        @Schema(description = "文件大小（字节）", example = "10240")
        private Long fileSize;
    }
}

