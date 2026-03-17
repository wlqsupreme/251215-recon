package org.bsq.tms.fee.modules.reconciliation.service;

import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffFlagSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.StorageBillImportConfigDownloadVO;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;

/**
 * 对账差异标记服务（顶层接口）
 */
public interface ReconDiffFlagService {

    StorageBillImportConfigDownloadVO.ReconDiffFlagVO getDiffFlag(ReconPerspective perspective, Long id);

    void saveDiffFlag(ReconDiffFlagSaveRequest request);
}


