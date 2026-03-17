package org.bsq.tms.fee.modules.accrual.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportRecordVO;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconNoteSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffFlagSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.StorageBillImportConfigDownloadVO;

import java.util.List;

/**
 * 仓租/账单导入记录应用服务
 */
public interface StorageBillImportRecordAppService {

    /**
     * 分页查询导入记录
     */
    IPage<StorageBillImportRecordVO> pageRecords(StorageBillImportListQueryRequest request);

    /**
     * 提交导入任务并记录
     */
    Long submitImportTask(StorageBillImportUploadRequest request);

    /**
     * 批量删除导入记录
     */
    void deleteRecords(StorageBillImportDeleteRequest request);

    /**
     * 查询导入记录详情
     */
    StorageBillImportRecordVO queryDetail(Long recordId);

    /**
     * 对账备注服务（落库实现）
     */
    interface ReconNoteService {

        StorageBillImportConfigDownloadVO.ReconNoteVO getNote(ReconPerspective perspective, Long id);

        void saveNote(ReconNoteSaveRequest request);
    }

    /**
     * 对账差异标记服务（落库实现）
     */
    interface ReconDiffFlagService {

        StorageBillImportConfigDownloadVO.ReconDiffFlagVO getDiffFlag(ReconPerspective perspective, Long id);

        void saveDiffFlag(ReconDiffFlagSaveRequest request);
    }
}

