package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 费用补录单详情 VO
 */
@Data
@Schema(description = "费用补录单详情视图对象")
public class ManualEntryDetailVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "补录单ID", example = "1001")
    private Long entryId;

    @Schema(description = "补录单号", example = "BL202501010001")
    private String entryNo;

    @Schema(description = "计费日期", example = "2025-01-12")
    private LocalDate billingDate;

    @Schema(description = "所属年月", example = "202501")
    private String accrualMonth;

    @Schema(description = "仓库代码", example = "SZ01")
    private String warehouseCode;

    @Schema(description = "国家编码", example = "US")
    private String country;

    @Schema(description = "币种", example = "USD")
    private String currency;

    @Schema(description = "销售渠道编码", example = "AMAZON")
    private String channel;

    @Schema(description = "店铺编码", example = "STORE001")
    private String storeCode;

    @Schema(description = "一级业务类型", example = "BIZ_L1")
    private String bizTypeLevel1;

    @Schema(description = "二级业务类型", example = "BIZ_L2")
    private String bizTypeLevel2;

    @Schema(description = "三级业务类型", example = "BIZ_L3")
    private String bizTypeLevel3;

    @Schema(description = "业务类型", example = "BIZ")
    private List<String> bizTypeList;

    @Schema(description = "系统出库单号", example = "CK202501010001")
    private String systemOutboundNo;

    @Schema(description = "海外仓单号", example = "HW202501010001")
    private String overseasOrderNo;

    @Schema(description = "平台订单号", example = "PF202501010001")
    private String platformOrderNo;

    @Schema(description = "ISA号", example = "PF202501010001")
    private String isa;

    @Schema(description = "业务单号/备注", example = "BIZ202501010001")
    private String bizDocNo;

    @Schema(description = "备注", example = "补录海外仓差额")
    private String remark;

    @Schema(description = "是否已计提：1-是 0-否", example = "0")
    private Integer accrualFlag;

    @Schema(description = "是否已失效：0-有效 1-失效", example = "0")
    private Integer invalidFlag;

    @Schema(description = "补录单总金额", example = "123.45")
    private BigDecimal totalAmount;

    @Schema(description = "明细列表")
    private List<ManualEntryDetailItemVO> details;

    @Schema(description = "创建人", example = "zhangsan")
    private String createdBy;

    @Schema(description = "创建时间", example = "2025-01-12 08:00:00")
    private LocalDateTime createdTime;

    @Schema(description = "更新人", example = "lisi")
    private String updatedBy;

    @Schema(description = "更新时间", example = "2025-01-13 09:00:00")
    private LocalDateTime updatedTime;

    @Data
    @Schema(description = "费用补录单明细项")
    public static class ManualEntryDetailItemVO implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @Schema(description = "明细ID", example = "2001")
        private Long detailId;

        @Schema(description = "行号", example = "1")
        private Integer lineNo;

        @Schema(description = "海外仓SKU", example = "SKU001")
        private String overseasSku;

        @Schema(description = "ITEM编码", example = "ITEM001")
        private String itemCode;

        @Schema(description = "Model", example = "MODEL001")
        private String model;

        @Schema(description = "费用类型一级编码", example = "FEE_L1")
        private String feeTypeLevel1;

        @Schema(description = "费用类型二级编码", example = "FEE_L2")
        private String feeTypeLevel2;

        @Schema(description = "费用类型三级编码", example = "FEE_L3")
        private String feeTypeLevel3;

        @Schema(description = "计费数量", example = "10")
        private BigDecimal quantity;

        @Schema(description = "计费单位", example = "件")
        private String unit;

        @Schema(description = "费用单价", example = "12.3456")
        private BigDecimal unitPrice;

        @Schema(description = "费用总价", example = "123.4560")
        private BigDecimal amount;

        @Schema(description = "备注", example = "补录仓储差额")
        private String remark;

        @Schema(description = "附件列表")
        private List<ManualEntryAttachmentVO> attachments;
    }

    @Data
    @Schema(description = "明细附件")
    public static class ManualEntryAttachmentVO implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @Schema(description = "附件ID", example = "3001")
        private Long attachmentId;

        @Schema(description = "文件名", example = "invoice.pdf")
        private String fileName;

        @Schema(description = "文件URL或Key", example = "https://oss.xxx/xxx.pdf")
        private String fileUrl;

        @Schema(description = "文件类型", example = "pdf")
        private String fileType;

        @Schema(description = "文件大小（字节）", example = "10240")
        private Long fileSize;
    }
}

