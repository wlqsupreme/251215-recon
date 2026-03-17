package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.Data;

/**
 * 对账配置列表查询请求
 */
@Data
public class ReconListQueryRequest {

    /**
     * 服务商编码
     */
    private String vendorCode;

    /**
     * sheet 名列表，可选
     */
    private List<String> sheetNames;
}


