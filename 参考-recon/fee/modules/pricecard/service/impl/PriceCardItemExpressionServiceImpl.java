package org.bsq.tms.fee.modules.pricecard.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardItemExpressionMapper;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardItemExpressionService;
import org.springframework.stereotype.Service;

/**
 * 价卡条件费用表达式表 Service 实现类
 */
@Service
@Slf4j
public class PriceCardItemExpressionServiceImpl extends ServiceImpl<PriceCardItemExpressionMapper, PriceCardItemExpression> implements IPriceCardItemExpressionService {

}

