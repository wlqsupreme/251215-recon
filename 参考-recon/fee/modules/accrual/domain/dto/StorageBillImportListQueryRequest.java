package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

/**
 * 仓租/账单导入记录列表查询请求
 */
@Schema(description = "仓租/账单导入记录列表查询请求")
public record StorageBillImportListQueryRequest(
        @Schema(description = "导入类型：BILL/RENT") StorageBillImportEnums.Type importType,
        @Schema(description = "记录状态：VALID/INVALID") StorageBillImportEnums.Status status,
        @Schema(description = "处理状态列表：PENDING/PROCESSING/SUCCESS/FAILED") List<StorageBillImportEnums.ProcessStatus> processStatusList,
        @Schema(description = "服务商编码集合") List<String> vendorCodes,
        @Schema(description = "发票号") String invoiceNo,
        @Schema(description = "国家代码列表") List<String> countryCodes,
        @Schema(description = "开始日期", example = "2025-08-01") LocalDate startDate,
        @Schema(description = "结束日期", example = "2025-09-01") LocalDate endDate,
        @Schema(description = "年月开始（格式：YYYY-MM，用于按年月筛选）", example = "2025-08") String yearMonthStart,
        @Schema(description = "年月结束（格式：YYYY-MM，用于按年月筛选）", example = "2025-09") String yearMonthEnd,
        @Min(value = 1, message = "pageNo 最小为1")
        @Schema(description = "页码(>=1)", example = "1") Integer pageNo,
        @Min(value = 1, message = "pageSize 最小为1")
        @Max(value = 200, message = "pageSize 最多200条")
        @Schema(description = "每页数量(1-200)", example = "20") Integer pageSize,
        @Schema(description = "排序字段，支持 id、created_time、updated_time", example = "id") String orderColumn,
        @Schema(description = "排序方式 asc/desc", example = "desc") String orderType
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int DEFAULT_PAGE_NO = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;

    public long resolvedPageNo() {
        return pageNo == null || pageNo < 1 ? DEFAULT_PAGE_NO : pageNo;
    }

    public long resolvedPageSize() {
        if (pageSize == null) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(Math.max(pageSize, 1), 200);
    }

    public String resolvedOrderColumn() {
        if (Objects.isNull(orderColumn) || orderColumn.isBlank()) {
            return "id";
        }
        return orderColumn.trim().toLowerCase(Locale.ROOT);
    }

    public String resolvedOrderType() {
        if (Objects.isNull(orderType) || orderType.isBlank()) {
            return "desc";
        }
        String normalized = orderType.trim().toLowerCase(Locale.ROOT);
        return ("asc".equals(normalized) || "desc".equals(normalized)) ? normalized : "desc";
    }
}

