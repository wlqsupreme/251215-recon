package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecg.bestqi.annotation.RealName;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 费用补录单列表展示 VO
 */
@Data
@Schema(description = "费用补录单列表视图对象")
public class ManualEntryListVO implements Serializable {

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

    @Schema(description = "仓库名称", example = "深圳一号仓")
    private String warehouseName;

    @Schema(description = "国家编码", example = "US")
    private String country;

    @Schema(description = "币种", example = "USD")
    private String currency;

    @Schema(description = "销售渠道编码", example = "AMAZON")
    private String channel;

    @Schema(description = "店铺编码", example = "STORE001")
    private String storeCode;

    @Schema(description = "系统出库单号", example = "CK202501010001")
    private String systemOutboundNo;

    @Schema(description = "海外仓单号", example = "HW202501010001")
    private String overseasOrderNo;

    @Schema(description = "平台订单号", example = "PF202501010001")
    private String platformOrderNo;

    @Schema(description = "ISA号", example = "PF202501010001")
    private String isa;

    @Schema(description = "是否已计提：1-是 0-否", example = "0")
    private Integer accrualFlag;

    @Schema(description = "是否已失效：0-有效 1-失效", example = "0", hidden = true)
    private Integer invalidFlag;

    @Schema(description = "是否已失效：0-有效 1-失效", example = "有效")
    private String invalidFlagShow;

    @Schema(description = "补录单明细条数", example = "3")
    private Integer detailCount;

    @Schema(description = "补录单总金额", example = "123.45")
    private BigDecimal totalAmount;

    @Schema(description = "是否存在附件 0-无 1-有", example = "1")
    private Integer attachmentFlag;

    @Schema(description = "创建人", example = "zhangsan")
    @RealName
    private String createdBy;

    @Schema(description = "创建时间", example = "2025-01-12 08:00:00")
    private LocalDateTime createdTime;
}

