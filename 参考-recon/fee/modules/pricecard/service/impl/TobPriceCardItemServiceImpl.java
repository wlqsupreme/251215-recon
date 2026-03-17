package org.bsq.tms.fee.modules.pricecard.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.domain.entity.TobPriceCardItem;
import org.bsq.tms.fee.modules.pricecard.mapper.TobPriceCardItemMapper;
import org.bsq.tms.fee.modules.pricecard.service.ITobPriceCardItemService;
import org.springframework.stereotype.Service;

/**
 * toB尾程价卡费用项表 Service 实现类
 */
@Service
@Slf4j
public class TobPriceCardItemServiceImpl extends ServiceImpl<TobPriceCardItemMapper, TobPriceCardItem> implements ITobPriceCardItemService {

}

