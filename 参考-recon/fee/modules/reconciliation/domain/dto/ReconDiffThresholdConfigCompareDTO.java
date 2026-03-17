package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @description: 差异阈值配置对比DTO - 用于操作日志记录
 *   字段与 ReconDiffThresholdVO 保持一致
 * @author: Awei
 * @date: 2026/1/4
 */
@Data
@ChangeObject
public class ReconDiffThresholdConfigCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ChangeField(name = "配置ID", primaryKey = true, order = 0)
    private Long id;

    @ChangeField(name = "配置类型", compare = true, order = 1)
    private StorageBillImportEnums.Type configType;

    @ChangeField(name = "服务商编码", compare = true, order = 2)
    private String vendorCode;

    @ChangeField(name = "服务商名称", compare = true, order = 3)
    private String vendorName;

    @ChangeField(name = "Sheet名称", compare = true, order = 4)
    private String sheetName;

    @ChangeField(name = "系数设置", compare = true, renderAsTable = true, order = 5)
    private List<ReconDiffThresholdMetric> metrics;

    @Data
    @ChangeObject
    public static class ReconDiffThresholdMetric {

        @NotBlank(message = "指标类型不能为空")
        @ChangeField(name = "类型",primaryKey = true, compare = true,order = 10)
        private String metricType;

        /**
         * 显示名称
         */
        @ChangeField(name = "显示名称", compare = true, order = 11)
        private String displayName;

        /**
         * 比例阈值（0.1 表示10%），与绝对值阈值互斥
         */
        @ChangeField(name = "比例阈值", compare = true,  order = 12)
        private String ratioThreshold;

        /**
         * 绝对值阈值，与比例阈值互斥
         */
        @ChangeField(name = "绝对值阈值", compare = true,  order = 13)
        private String absThreshold;
    }


}

