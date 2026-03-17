package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualSnapshotQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualStatisticsVO;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【fee_accrual_detail(费用计提分摊明细表)】的数据库操作Mapper
* @createDate 2025-11-10 10:28:48
*/
@Mapper
public interface FeeAccrualDetailMapper extends BaseMapper<FeeAccrualDetail> {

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
     * 根据business_code匹配计提数据（使用LEFT JOIN查询）
     * <p>
     * 根据business_code在快照表中查找，然后LEFT JOIN明细表
     * 因为一个business_code可能对应多个快照，所以使用LEFT JOIN
     *
     * @param businessCode 业务编码
     * @param item         item
     * @param feeDimension 费用维度
     * @return 匹配的计提数据列表
     */
    List<FeeAccrualDetail> selectByBusinessCode(@Param("businessCode") String businessCode,
                                                @Param("item") String item,
                                                @Param("feeDimension") String feeDimension);

    /**
     * 游标方式查询导出列表，按id升序并限制条数
     */
    List<AccrualDetailListVO> listDetailForExport(@Param("request") AccrualSnapshotQueryRequest request);
}




