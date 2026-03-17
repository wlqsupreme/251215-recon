package org.bsq.tms.fee.modules.reconciliation.service;

import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;

import java.util.List;

/**
 * @description:  批量丰富化对账结果接口
 * @author: Awei
 * @date: 2025/12/22
 */
public interface ReconDetailEnrichmentService {

    /**
     * 批量丰富化对账结果数据 查询各种映射关系并填充到明细VO中
     *
     * @param detailVOList 计提明细VO列表
     */
    void enrichAccrualDetails(List<ReconResultBaseVO> detailVOList, String perspective);
}
