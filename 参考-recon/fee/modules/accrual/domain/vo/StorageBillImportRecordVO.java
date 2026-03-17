package org.bsq.tms.fee.modules.accrual.domain.vo;

import com.alibaba.fastjson.JSONObject;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Value;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.common.task.entity.CommonTaskInfo;

/**
 * 仓租/账单导入记录展示对象
 */
@Value
@Builder
@Schema(description = "仓租/账单导入记录")
public class StorageBillImportRecordVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "记录ID")
    Long id;

    @Schema(description = "任务ID")
    Long taskId;

    @Schema(description = "导入类型")
    StorageBillImportEnums.Type importType;

    @Schema(description = "服务商编码")
    String vendorCode;

    @Schema(description = "服务商名称")
    String vendorName;

    @Schema(description = "发票号")
    String invoiceNo;

    @Schema(description = "国家代码")
    String countryCode;

    @Schema(description = "开始日期")
    LocalDate startDate;

    @Schema(description = "结束日期")
    LocalDate endDate;

    @Schema(description = "状态")
    StorageBillImportEnums.Status status;

    @Schema(description = "处理状态")
    StorageBillImportEnums.ProcessStatus processStatus;

    @Schema(description = "异常明细")
    List<String> exceptionMessages;

    @Schema(description = "文件名称")
    String fileName;

    @Schema(description = "扩展信息")
    JSONObject extInfo;

    @Schema(description = "任务信息(common_task_info)")
    CommonTaskInfo taskInfo;

    @Schema(description = "创建时间")
    LocalDateTime createdTime;

    @Schema(description = "更新时间")
    LocalDateTime updatedTime;

    @Schema(description = "导入人")
    String createdBy;

    @Schema(description = "账单月份(格式: YYYY-MM)")
    String importYearMonth;
}

