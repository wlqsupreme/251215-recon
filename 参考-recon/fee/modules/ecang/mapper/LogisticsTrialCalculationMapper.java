package org.bsq.tms.fee.modules.ecang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.ecang.domain.entity.LogisticsTrialCalculation;

import java.util.List;

/**
 * 物流试算结果Mapper接口
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Mapper
public interface LogisticsTrialCalculationMapper extends BaseMapper<LogisticsTrialCalculation> {

    /**
     * 批量插入试算结果
     * 
     * @param calculationList 试算结果列表
     * @return 插入成功的记录数
     */
    int batchInsert(@Param("list") List<LogisticsTrialCalculation> calculationList);

    /**
     * 根据批次号查询
     * 
     * @param requestBatchNo 请求批次号
     * @return 试算结果列表
     */
    List<LogisticsTrialCalculation> selectByBatchNo(@Param("requestBatchNo") String requestBatchNo);
}

