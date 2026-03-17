package org.bsq.tms.fee.modules.reconciliation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffDetailVO;

import java.util.List;
import java.util.Map;

/**
 * @author linyinghao
 * @description 针对表【recon_diff_detail(对账差异明细)】的数据库操作Service
 * @createDate 2025-12-11 20:12:17
 */
public interface ReconDiffDetailService extends IService<ReconDiffDetail> {


    /**
     * 查询差异明细（根据账单ID和视角）
     * 优先取用户打标，无则取系统打标
     *
     * @param reconViewId
     * @param perspective
     * @return
     */
    List<ReconDiffDetailVO> selectDetailList(Long reconViewId, String perspective);

    /**
     * 按优先级查询差异明细（优先用户打标，无则系统打标）
     * 如果存在CLEARED记录，只返回CLEARED
     *
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @return 差异明细列表，如果存在CLEARED则只返回CLEARED
     */
    List<ReconDiffDetailVO> selectDetailListWithPriority(Long reconViewId, String perspective);

    /**
     * 批量查询差异标记名称（Java层处理优先级和CLEARED逻辑）
     * 
     * @param reconViewIds view表ID列表
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @return Map<reconViewId, diffFlagName>，key为viewId，value为差异标记名称（逗号分隔的中文描述），如果为null表示已清空（CLEARED）
     */
    Map<Long, String> selectBatchDiffFlagName(List<Long> reconViewIds, String perspective);

    /**
     * 逻辑删除指定reconViewId和perspective的旧系统自动打标记录（tag_source = 0）
     * 
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     */
    void deleteOldSystemTagsForReconView(Long reconViewId, String perspective);
}
