package org.bsq.tms.fee.modules.reconciliation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconSnapshotQueryRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【recon_accrual_view(对账结果视图-计提视角)】的数据库操作Service
* @createDate 2025-12-11 20:12:17
*/
public interface ReconAccrualViewService extends IService<ReconAccrualView> {

    /**
     * 游标方式查询导出列表，按id升序并限制条数
     */
    List<ReconResultBaseVO> listDetailForExport(ReconSnapshotQueryRequest request);

    /**
     * 游标方式查询差异导出列表，按id升序并限制条数
     */
    List<ReconResultBaseVO> listDiffForExport(ReconSnapshotQueryRequest request);
}
