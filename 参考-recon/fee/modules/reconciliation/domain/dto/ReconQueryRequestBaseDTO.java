package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconDateField;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconFeeField;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.VendorQueryType;

import java.util.Date;
import java.util.List;

/**
 * 查询入参公共字段参数
 */
@Schema(description = "查询入参公共字段参数")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReconQueryRequestBaseDTO {

    @NotNull
    @Schema(description = "视角：BILL/ACCRUAL", requiredMode = Schema.RequiredMode.REQUIRED, example = "BILL")
    private ReconPerspective perspective;

    @Schema(description = "服务商简称（仅当 vendorCodeKeyword 为空时生效）", example = "海外仓")
    private String providerShortName;

    @Size(max = 20)
    @Schema(description = "服务商代码关键词（用于 bsq_vendor_code / ecm_vendor_code）；为空时才启用 provider_short_name 过滤", example = "TIKTOK")
    private String vendorCodeKeyword;

    @Schema(description = "服务商查询类型（同时指定来源+模糊/精确）：BSQ_FUZZY/BSQ_EXACT/ECM_FUZZY/ECM_EXACT", example = "BSQ_FUZZY")
    private VendorQueryType vendorQueryType;

    @Schema(description = "日期字段：billingDate/orderTime/estimatedPickupTime/shippingTime", example = "billingDate")
    private ReconDateField dateField;

    @Schema(description = "日期开始（根据 dateField 决定格式：yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss）", example = "2025-12-01")
    private String startDate;

    @Schema(description = "日期结束（根据 dateField 决定格式：yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss）", example = "2025-12-15")
    private String endDate;

    @Schema(description = "仓库名称（模糊）", example = "深圳仓")
    private String warehouseName;

    @Schema(description = "平台单号批量原始字符串，前端传原文", example = "NO1,NO2")
    private String platformOrderNosRaw;

    @Schema(description = "（关键）系统业务单号批量原始字符串", example = "BIZ1,BIZ2")
    private String businessOrderNosRaw;

    @Schema(description = "跟踪号批量原始字符串")
    private String trackingNosRaw;

    @Schema(description = "参考单号批量原始字符串")
    private String referenceOrderNosRaw;

    @Schema(description = "海外仓单号批量原始字符串")
    private String overseasOrderNosRaw;

    @Schema(description = "ISA号批量原始字符串")
    private String isaNosRaw;

    @Schema(description = "ARN号批量原始字符串")
    private String arnNosRaw;

    @Schema(description = "发票号批量原始字符串", example = "test01")
    private String invoiceNosRaw;

    @Schema(description = "三级业务类型列表（多选）", example = "[\"OUT_SD_VCDF\",\"OUT_SD_VCPO\"]")
    private List<String> bizTypeLevel3List;

    @Schema(description = "差异标记列表（用户打标）（查询条件：按 recon_diff_detail.diff_type 过滤，tag_source=1，允许传入空值表示清空所有标签）")
    private List<String> diffTypeUser;

    @Schema(description = "差异标记列表（系统打标）（查询条件：按 recon_diff_detail.diff_type 过滤，tag_source=0）")
    private List<String> diffTypeSystem;

    @Schema(description = "sheet 名列表")
    private List<String> sheetNames;

    @Schema(description = "国家列表")
    private List<String> countries;

    @Schema(description = "费用字段（对象6）：feeType/feeName/feeItem（三选一）", example = "feeType")
    private ReconFeeField feeField;

    @Size(max = 64)
    @Schema(description = "费用关键词（对象6）", example = "WAREHOUSE_RENT")
    private String feeKeyword;

    @Schema(description = "费用小类列表（多选）", example = "[\"基础仓租\",\"库内增值服务费\"]")
    private List<String> feeTypeLevel3List;
    @Size(min = 1, max = 64)
    @Schema(description = "排序字段", example = "id", defaultValue = "id")
    private String column;

    @Pattern(regexp = "(?i)asc|desc")
    @Schema(description = "排序方式 asc/desc", example = "desc", defaultValue = "desc", allowableValues = {"asc", "desc"})
    private String order;

    @Schema(description = "处理后的开始日期", requiredMode = Schema.RequiredMode.NOT_REQUIRED, hidden = true)
    private Date startTime;

    @Schema(description = "处理后的结束日期", requiredMode = Schema.RequiredMode.NOT_REQUIRED, hidden = true)
    private Date endTime;

}
