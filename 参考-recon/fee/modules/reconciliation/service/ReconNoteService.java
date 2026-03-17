package org.bsq.tms.fee.modules.reconciliation.service;

import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconNoteSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.StorageBillImportConfigDownloadVO;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;

/**
 * 对账备注服务（顶层接口）
 */
public interface ReconNoteService {

    StorageBillImportConfigDownloadVO.ReconNoteVO getNote(ReconPerspective perspective, Long id);

    void saveNote(ReconNoteSaveRequest request);
}


