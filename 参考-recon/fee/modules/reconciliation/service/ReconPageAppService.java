package org.bsq.tms.fee.modules.reconciliation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconExportRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryRequestDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;

/**
 * 对账分页查询应用服务（/recon/page）
 */
public interface ReconPageAppService {

    IPage<ReconResultBaseVO> page(ReconQueryRequestDTO request);

    /**
     * 导出任务
     *
     * @param request 请求
     * @return 任务ID
     */
    Object submitExportTask(ReconExportRequest request);

    /**
     * 差异导出任务
     *
     * @param request 请求
     * @return 任务ID 或错误消息
     */
    Object submitDiffExportTask(ReconExportRequest request);
}


