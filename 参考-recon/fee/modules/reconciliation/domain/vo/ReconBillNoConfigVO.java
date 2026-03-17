package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconBillNoRuleDTO;

/**
 * 对账单号配置视图
 */
@Data
@Builder
public class ReconBillNoConfigVO {

    private Long id;

    private StorageBillImportEnums.Type configType;

    private String vendorCode;

    private String vendorName;

    private String sheetName;

    private List<ReconBillNoRuleDTO> rules;
}


