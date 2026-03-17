package org.bsq.tms.fee.modules.ecang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.ecang.domain.entity.LogisticsTrialFee;

import java.util.List;

/**
 * 物流试算费用明细Mapper接口
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Mapper
public interface LogisticsTrialFeeMapper extends BaseMapper<LogisticsTrialFee> {

    /**
     * 批量插入费用明细
     * 
     * @param feeList 费用明细列表
     * @return 插入成功的记录数
     */
    int batchInsert(@Param("list") List<LogisticsTrialFee> feeList);

    /**
     * 根据试算结果ID查询费用明细
     * 
     * @param trialCalculationId 试算结果ID
     * @return 费用明细列表
     */
    List<LogisticsTrialFee> selectByTrialCalculationId(@Param("trialCalculationId") Long trialCalculationId);

    /**
     * 根据批次号查询费用明细
     * 
     * @param requestBatchNo 请求批次号
     * @return 费用明细列表
     */
    List<LogisticsTrialFee> selectByBatchNo(@Param("requestBatchNo") String requestBatchNo);
}

