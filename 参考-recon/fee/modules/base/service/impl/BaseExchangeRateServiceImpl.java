package org.bsq.tms.fee.modules.base.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;
import org.bsq.tms.fee.modules.base.mapper.BaseExchangeRateMapper;
import org.bsq.tms.fee.modules.base.service.IBaseExchangeRateService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 汇率 Service 实现类
 */
@Service
@Slf4j
public class BaseExchangeRateServiceImpl extends ServiceImpl<BaseExchangeRateMapper, BaseExchangeRate> 
        implements IBaseExchangeRateService {

    @Override
    public BaseExchangeRate getLatestEffectiveRate(String baseCurrency, String transactionCurrency) {
        log.info("查询最新生效汇率，基本货币: {}, 交易货币: {}", baseCurrency, transactionCurrency);
        return baseMapper.getLatestEffectiveRate(baseCurrency, transactionCurrency);
    }

    @Override
    public List<BaseExchangeRate> getLatestEffectiveRateList(@NotNull String baseCurrency, String taskType) {
        log.info("查询最新生效汇率列表,基本货币: {}, 交易货币: {}", baseCurrency, taskType);
        return baseMapper.getLatestEffectiveRateList(baseCurrency, taskType);
    }

    @Override
    public BaseExchangeRate getById(Long id) {
        return baseMapper.selectById(id);
    }
}

