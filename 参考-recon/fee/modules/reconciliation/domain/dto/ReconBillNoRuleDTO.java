package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

/**
 * 对账单号映射规则
 */
@Data
public class ReconBillNoRuleDTO {

    /**
     * 账单字段（必填）
     */
    @NotBlank(message = "账单字段不能为空")
    private String field;

    /**
     * 显示名称
     */
    private String displayName;

    /**
     * 是否启用
     */
    @NotNull(message = "启用状态不能为空")
    private Boolean enabled;

    /**
     * 优先级，越小优先级越高
     */
    @NotNull(message = "优先级不能为空")
    private Integer priority;

    /**
     * 计提侧映射字段（可多选，按顺序取首个非空）
     */
    private List<String> mappingFields;
}


