package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualSnapshotQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeWaitingAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualStatisticsVO;

import java.util.List;

/**
 * 待计提明细表 Mapper
 * @author tms
 * @description 针对表【fee_waiting_accrual_detail(待计提明细表)】的数据库操作Mapper
 */
@Mapper
public interface FeeWaitingAccrualDetailMapper extends BaseMapper<FeeWaitingAccrualDetail> {

    /**
     * 明细列表分页查询（以明细表为主，LEFT JOIN 快照表）
     *
     * @param page 分页对象
     * @param request 查询条件
     * @return 明细列表分页结果
     */
    IPage<AccrualDetailListVO> pageDetailList(Page<AccrualDetailListVO> page, @Param("request") AccrualSnapshotQueryRequest request);

    /**
     * 查询统计信息（不分页）
     *
     * @param request 查询条件
     * @return 统计信息
     */
    AccrualStatisticsVO getStatistics(@Param("request") AccrualSnapshotQueryRequest request);

    /**
     * 游标方式查询导出列表，按id升序并限制条数
     */
    List<AccrualDetailListVO> listDetailForExport(@Param("request") AccrualSnapshotQueryRequest request);

}
