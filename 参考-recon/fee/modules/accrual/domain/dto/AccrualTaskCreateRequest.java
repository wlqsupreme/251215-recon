package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

/**
 * 计提任务创建请求
 */
@Data
@Schema(description = "创建计提任务请求")
public class AccrualTaskCreateRequest {

    /**
     * 计费开始日期（包含）
     */
    @NotNull(message = "计费开始日期不能为空")
    @Schema(description = "计费开始日期（包含）", example = "2025-10-01")
    private LocalDate startBillingDate;

    /**
     * 计费结束日期（包含）
     */
    @NotNull(message = "计费结束日期不能为空")
    @Schema(description = "计费结束日期（包含）", example = "2025-10-10")
    private LocalDate endBillingDate;

    /**
     * 仓库编码列表
     */
    @NotEmpty(message = "仓库编码不能为空")
    @Size(max = 50, message = "仓库编码数量不能超过50个")
    @Schema(description = "目标仓库编码集合", example = "[\"WH001\",\"WH002\"]")
    private List<String> warehouseCodes;

    /**
     * 渠道编码列表
     */
    @Size(max = 50, message = "渠道数量不能超过50个")
    @Schema(description = "渠道编码集合，当前仅支持单渠道", example = "[\"AMAZON\"]")
    private List<String> channels;

    /**
     * 一级业务类型
     */
    @Schema(description = "一级业务类型", example = "STORAGE")
    private String bizTypeLevel1;

    /**
     * 二级业务类型
     */
    @Schema(description = "二级业务类型", example = "COLD_CHAIN")
    private String bizTypeLevel2;

    /**
     * 三级业务类型
     */
    @Schema(description = "三级业务类型", example = "FBA")
    private String bizTypeLevel3;

    /**
     * 来源类型 IMS/RENT/MANUAL
     */
    @Schema(description = "来源类型（IMS/RENT/MANUAL）", example = "IMS")
    private String sourceType;

    /**
     * 备注
     */
    @Size(max = 512, message = "备注长度不能超过512个字符")
    @Schema(description = "任务说明或备注信息", example = "10月海外仓费用计提")
    private String remark;
}


