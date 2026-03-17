package org.bsq.tms.fee.modules.accrual.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualExportRequest;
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
     * 根据费用映射条件匹配计提数据（统一方法，支持动态条件）
     * <p>
     * 支持以下可选条件组合：
     * - businessCode: 业务编码（可选）
     * - overseasSku: 海外仓SKU（可选）
     * - orderNo + orderField: 对账单号及字段类型（可选，支持overseas_order_no/platform_order_no/tracking_no/isa）
     * <p>
     * 必需条件：
     * - serviceProvider: 服务商
     * - feeTypeLevel1: 费用类型一级
     * - feeTypeLevel2: 费用类型二级
     * - feeDimension: 费用维度
     *
     * @param businessCode    业务编码（可选）
     * @param overseasSku     海外仓SKU（可选）
     * @param orderNo         对账单号（可选）
     * @param orderField      对账单号字段名（可选：overseas_order_no/platform_order_no/tracking_no/isa）
     * @param serviceProvider 服务商（必需，对应d.service_provider）
     * @param feeTypeLevel1   费用类型一级（必需，对应d.fee_type_level1）
     * @param feeTypeLevel2   费用类型二级（必需，对应d.fee_type_level2）
     * @param feeDimension    费用维度（必需，对应d.fee_dimension）
     * @return 匹配的计提数据列表
     */
    List<FeeAccrualDetail> selectByFeeMappingConditions(@Param("businessCode") String businessCode,
                                                         @Param("overseasSku") String overseasSku,
                                                         @Param("orderNo") String orderNo,
                                                         @Param("orderField") String orderField,
                                                         @Param("serviceProvider") String serviceProvider,
                                                         @Param("feeTypeLevel1") String feeTypeLevel1,
                                                         @Param("feeTypeLevel2") String feeTypeLevel2,
                                                         @Param("feeDimension") String feeDimension);

    /**
     * 游标方式查询导出列表，按id升序并限制条数
     */
    List<AccrualDetailListVO> listDetailForExport(@Param("request") AccrualSnapshotQueryRequest request);
}




