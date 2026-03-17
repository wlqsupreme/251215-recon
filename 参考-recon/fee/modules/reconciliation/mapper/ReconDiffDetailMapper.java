package org.bsq.tms.fee.modules.reconciliation.mapper;

import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffDetailVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【recon_diff_detail(对账差异明细)】的数据库操作Mapper
* @createDate 2025-12-11 20:12:17
* @Entity generator.domain.ReconDiffDetail
*/
public interface ReconDiffDetailMapper extends BaseMapper<ReconDiffDetail> {

    /**
     * 将指定 viewId+视角 下的差异明细标记为"用户标记来源"
     */
    int updateTagSourceToUser(@Param("reconViewId") Long reconViewId, @Param("perspective") String perspective);

    /**
     * 逻辑删除指定viewId+perspective的所有用户打标记录（is_deleted=1）
     * 用于PUT接口清除旧的用户打标记录
     *
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @return 更新的记录数
     */
    int deleteUserTags(@Param("reconViewId") Long reconViewId,
                       @Param("perspective") String perspective);

    /**
     * 查询指定条件的记录（不区分tag_source）
     * 用于PUT接口检查是否存在指定diff_type的记录
     *
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @param diffType 差异类型code（如：AMOUNT_DIFF, CLEARED等）
     * @return 差异明细实体（如果存在），不存在返回null
     */
    ReconDiffDetail selectByViewIdAndDiffType(@Param("reconViewId") Long reconViewId,
                                              @Param("perspective") String perspective,
                                              @Param("diffType") String diffType);

    /**
     * 查询指定viewId+perspective+tagSource的记录
     * 用于GET接口和POST接口的优先级查询
     *
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @param tagSource 打标来源（0-系统打标，1-用户打标）
     * @return 差异明细列表（只返回id和diff_type字段）
     */
    List<ReconDiffDetailVO> selectByViewIdAndPerspective(
            @Param("reconViewId") Long reconViewId,
            @Param("perspective") String perspective,
            @Param("tagSource") Integer tagSource);

    /**
     * 查询指定条件的用户打标记录（只查询 tag_source=1）
     * 用于PUT接口检查是否存在用户打标的指定diff_type记录
     * 如果存在，恢复 is_deleted=0；如果不存在，新增记录
     *
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @param diffType 差异类型code（如：AMOUNT_DIFF等）
     * @return 差异明细实体（如果存在且tag_source=1），不存在返回null
     */
    ReconDiffDetail selectUserTagByViewIdAndDiffType(@Param("reconViewId") Long reconViewId,
                                                      @Param("perspective") String perspective,
                                                      @Param("diffType") String diffType);

    /**
     * 查询指定条件的记录（包括已逻辑删除的记录）
     * 用于清空操作时查找CLEARED记录，即使已被逻辑删除也能找到
     *
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @param diffType 差异类型code（如：CLEARED等）
     * @return 差异明细实体（如果存在，包括is_deleted=1的记录），不存在返回null
     */
    ReconDiffDetail selectByViewIdAndDiffTypeIncludeDeleted(@Param("reconViewId") Long reconViewId,
                                                             @Param("perspective") String perspective,
                                                             @Param("diffType") String diffType);

    /**
     * 查询指定条件的用户打标记录（包括已逻辑删除的记录）
     * 用于PUT接口正常设置时查找用户打标记录，即使已被逻辑删除也能找到
     * 这样可以反复启用同一条记录，而不是每次都新增
     *
     * @param reconViewId view表ID（recon_bill_view/recon_accrual_view.id）
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @param diffType 差异类型code（如：AMOUNT_DIFF等）
     * @return 差异明细实体（如果存在且tag_source=1，包括is_deleted=1的记录），不存在返回null
     */
    ReconDiffDetail selectUserTagByViewIdAndDiffTypeIncludeDeleted(@Param("reconViewId") Long reconViewId,
                                                                    @Param("perspective") String perspective,
                                                                    @Param("diffType") String diffType);

    /**
     * 批量查询差异明细（返回基础字段，供Java层处理优先级和CLEARED逻辑）
     * 
     * @param reconViewIds view表ID列表
     * @param perspective 视角（大写：BILL/ACCRUAL）
     * @return 差异明细列表，包含recon_view_id、diff_type、tag_source字段
     */
    List<ReconDiffDetailVO> selectBatchDetailList(
            @Param("reconViewIds") List<Long> reconViewIds,
            @Param("perspective") String perspective);
}




