package org.bsq.tms.fee.modules.reconciliation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconSnapshotQueryRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconAccrualViewService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【recon_accrual_view(对账结果视图-计提视角)】的数据库操作Service实现
* @createDate 2025-12-11 20:12:17
*/
@Service
public class ReconAccrualViewServiceImpl extends ServiceImpl<ReconAccrualViewMapper, ReconAccrualView>
    implements ReconAccrualViewService{

    @Override
    public List<ReconResultBaseVO> listDetailForExport(ReconSnapshotQueryRequest request) {
        return baseMapper.listDetailForExport(request, request.getCtx().getDateColumn(), request.getCtx().getFeeColumn(), request.getPerspective().name(),
                request.getCtx().getBsqVendorCodes(), request.getCtx().getEcmVendorCodes(), request.getCtx().getWarehouseCodes(),
                request.getCtx().getPlatformOrderNoList(), request.getCtx().getKeyBusinessCodeList(), request.getCtx().getTrackingNoList(), request.getCtx().getReferenceOrderNoList(),
                request.getCtx().getOverseasOrderNoList(), request.getCtx().getIsaNoList(), request.getCtx().getArnNoList(), request.getCtx().getInvoiceNoList(),
                request.getCtx().getEffectiveFeeCodes(), request.getCtx().getEffectiveBizCodes());
    }

    @Override
    public List<ReconResultBaseVO> listDiffForExport(ReconSnapshotQueryRequest request) {
        return baseMapper.listDiffForExport(request, request.getCtx().getDateColumn(), request.getCtx().getFeeColumn(), request.getPerspective().name(),
                request.getCtx().getBsqVendorCodes(), request.getCtx().getEcmVendorCodes(), request.getCtx().getWarehouseCodes(),
                request.getCtx().getPlatformOrderNoList(), request.getCtx().getKeyBusinessCodeList(), request.getCtx().getTrackingNoList(), request.getCtx().getReferenceOrderNoList(),
                request.getCtx().getOverseasOrderNoList(), request.getCtx().getIsaNoList(), request.getCtx().getArnNoList(), request.getCtx().getInvoiceNoList(),
                request.getCtx().getEffectiveFeeCodes(), request.getCtx().getEffectiveBizCodes());
    }
}




