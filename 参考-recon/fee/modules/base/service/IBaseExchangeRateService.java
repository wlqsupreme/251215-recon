package org.bsq.tms.fee.modules.base.service;

import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.constraints.NotNull;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;

import java.util.List;

/**
 * 汇率 Service
 */
public interface IBaseExchangeRateService extends IService<BaseExchangeRate> {

    /**
     * 查询最新生效的汇率
     * 
     * @param baseCurrency 基本货币
     * @param transactionCurrency 交易货币
     * @return 汇率记录
     */
    BaseExchangeRate getLatestEffectiveRate(String baseCurrency, String transactionCurrency);

    /**
     * 获取最新汇率列表
     *
     * @param baseCurrency 基本货币
     * @param taskType 任务类型
     * @return 汇率列表
     */
    List<BaseExchangeRate> getLatestEffectiveRateList(@NotNull String baseCurrency, String taskType);


    /**
     * 根据ID 查询汇率
     * @param id
     * @return
     */
    BaseExchangeRate getById(Long id);
}

