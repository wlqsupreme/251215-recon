package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Data;

/**
 * 差异阈值配置保存请求
 */
@Data
public class ReconDiffThresholdSaveRequest {

    /**
     * 配置ID，更新时传入
     */
    private Long id;

    /**
     * 服务商编码
     */
    @NotBlank(message = "服务商编码不能为空")
    private String vendorCode;

    /**
     * 服务商名称（冗余）
     */
    private String vendorName;

    /**
     * 账单sheet名/分组，可选
     */
    private String sheetName;

    /**
     * 指标配置
     */
    @Valid
    @NotEmpty(message = "指标配置不能为空")
    private List<ReconDiffThresholdMetricDTO> metrics;
}


