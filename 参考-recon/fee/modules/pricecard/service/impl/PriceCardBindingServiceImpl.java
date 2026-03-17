package org.bsq.tms.fee.modules.pricecard.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardBindingMapper;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardBindingService;
import org.springframework.stereotype.Service;

/**
 * 价卡-仓库/服务商绑定表 Service 实现类
 */
@Service
@Slf4j
public class PriceCardBindingServiceImpl extends ServiceImpl<PriceCardBindingMapper, PriceCardBinding> implements IPriceCardBindingService {

}

