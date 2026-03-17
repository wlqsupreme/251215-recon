package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Data;

/**
 * 对账单号配置保存请求
 */
@Data
public class ReconBillNoConfigSaveRequest {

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
     * 服务商名称（冗余展示用）
     */
    private String vendorName;

    /**
     * 账单sheet名/分组（用户配置的Sheetname）
     */
    private String sheetName;

    /**
     * 配置项列表
     */
    @NotEmpty(message = "配置规则不能为空")
    @Valid
    private List<ReconBillNoRuleDTO> rules;
}


