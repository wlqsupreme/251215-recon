package org.bsq.tms.fee.modules.reconciliation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryAssembleContext;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryRequestDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;

/**
 * 对账分页查询领域服务（仅负责分流与执行查询）
 */
public interface ReconPageDomainService {

    IPage<ReconResultBaseVO> page(ReconQueryRequestDTO request, ReconQueryAssembleContext ctx);
}


