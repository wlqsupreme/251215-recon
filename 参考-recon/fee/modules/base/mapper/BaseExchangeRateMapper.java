package org.bsq.tms.fee.modules.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;

import java.util.List;

/**
 * 汇率 Mapper
 */
@Mapper
public interface BaseExchangeRateMapper extends BaseMapper<BaseExchangeRate> {

    /**
     * 查询最新生效的汇率
     * 
     * @param baseCurrency 基本货币
     * @param transactionCurrency 交易货币
     * @return 汇率记录
     */
    BaseExchangeRate getLatestEffectiveRate(@Param("baseCurrency") String baseCurrency, 
                                            @Param("transactionCurrency") String transactionCurrency);

    /**
     * 查询最新生效的汇率列表
     * @param baseCurrency 本币
     * @param taskType 任务类型
     * @return
     */
    List<BaseExchangeRate> getLatestEffectiveRateList(@Param("baseCurrency") String baseCurrency,
                                                      @Param("taskType") String taskType);
}

