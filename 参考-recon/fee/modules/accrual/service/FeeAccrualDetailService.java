package org.bsq.tms.fee.modules.accrual.service;

import java.util.List;

import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualSnapshotQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualStatisticsVO;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author linyinghao
* @description 针对表【fee_accrual_detail(费用计提分摊明细表)】的数据库操作Service
* @createDate 2025-11-10 10:28:48
*/
public interface FeeAccrualDetailService extends IService<FeeAccrualDetail> {

    /**
     * 明细列表分页查询（以明细表为主，LEFT JOIN 快照表）
     *
     * @param page 分页对象
     * @param request 查询条件
     * @return 明细列表分页结果
     */
    IPage<AccrualDetailListVO> pageDetailList(Page<AccrualDetailListVO> page, AccrualSnapshotQueryRequest request);

    /**
     * 查询统计信息（不分页）
     *
     * @param request 查询条件
     * @return 统计信息
     */
    AccrualStatisticsVO getStatistics(AccrualSnapshotQueryRequest request);

    /**
     * 游标方式查询导出列表，按id升序并限制条数
     */
    List<AccrualDetailListVO> listDetailForExport(AccrualSnapshotQueryRequest request);

    List<FeeAccrualDetail> getListByOrderNos(List<String> orderNoS);

    /**
     * 更新计提明细对账标记
     * 
     * @param accrualDetailId 计提明细ID
     * @param status 对账状态：0-未对账，1-已对账
     * @param issueFlag 异常标记：0-正常，1-异常
     * @param issueType 异常类型
     */
    void updateReconciledFlag(Long accrualDetailId, Integer status, Integer issueFlag, String issueType);

    /**
     * 检查快照下所有明细是否都已对账完成
     * 
     * @param snapshotId 快照ID
     * @return true-所有明细都已对账完成，false-存在未对账的明细
     */
    boolean isAllDetailsReconciled(Long snapshotId);
}
