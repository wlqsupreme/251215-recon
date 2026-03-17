package org.bsq.tms.fee.modules.pricecard.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.domain.entity.WarehousePriceCardItem;
import org.bsq.tms.fee.modules.pricecard.mapper.WarehousePriceCardItemMapper;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePriceCardItemService;
import org.springframework.stereotype.Service;

/**
 * 仓库价卡费用项明细表 Service 实现类
 */
@Service
@Slf4j
public class WarehousePriceCardItemServiceImpl extends ServiceImpl<WarehousePriceCardItemMapper, WarehousePriceCardItem> implements IWarehousePriceCardItemService {

}

