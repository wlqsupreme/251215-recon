package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import lombok.Data;

/**
 * 差异阈值指标配置
 */
@Data
public class ReconDiffThresholdMetricDTO {

    /**
     * 指标类型：length/width/height/volume/weight/amount/qty/box/sku 等
     */
    @NotBlank(message = "指标类型不能为空")
    private String metricType;

    /**
     * 显示名称
     */
    private String displayName;

    /**
     * 比例阈值（0.1 表示10%），与绝对值阈值互斥
     */
    private BigDecimal ratioThreshold;

    /**
     * 绝对值阈值，与比例阈值互斥
     */
    private BigDecimal absThreshold;
}


