package org.bsq.tms.fee.modules.pricecard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.service.IEccangPriceCardBindingLogService;
import org.bsq.tms.fee.modules.pricecard.domain.entity.EccangPriceCardBindingLog;
import org.bsq.tms.fee.modules.pricecard.mapper.EccangPriceCardBindingLogMapper;
import org.springframework.stereotype.Service;

/**
 * 易仓价卡绑定记录表 Service 实现类
 */
@Service
@Slf4j
public class EccangPriceCardBindingLogServiceImpl extends ServiceImpl<EccangPriceCardBindingLogMapper, EccangPriceCardBindingLog> 
        implements IEccangPriceCardBindingLogService {

    @Override
    public void softDeleteHistoryBindings(Long priceCardId, Long warehouseId) {
        log.debug("软删除历史绑定记录，priceCardId: {}, warehouseId: {}", priceCardId, warehouseId);
        
        this.update(new LambdaUpdateWrapper<EccangPriceCardBindingLog>()
                .set(EccangPriceCardBindingLog::getIsDeleted, 1)
                .eq(EccangPriceCardBindingLog::getPriceCardId, priceCardId)
                .eq(EccangPriceCardBindingLog::getWarehouseId, warehouseId)
                .eq(EccangPriceCardBindingLog::getIsDeleted, 0)
        );
        
        log.debug("历史绑定记录软删除完成");
    }

    @Override
    public EccangPriceCardBindingLog createBinding(Long priceCardId, Long warehouseId, Long ecPriceCardId) {
        log.debug("创建新的绑定记录，priceCardId: {}, warehouseId: {}, ecPriceCardId: {}", 
                priceCardId, warehouseId, ecPriceCardId);
        
        EccangPriceCardBindingLog binding = new EccangPriceCardBindingLog()
                .setPriceCardId(priceCardId)
                .setWarehouseId(warehouseId)
                .setEcPriceCardId(ecPriceCardId)
                .setIsDeleted(0);
        
        this.save(binding);
        
        log.debug("绑定记录创建成功，ID: {}", binding.getId());
        return binding;
    }

    @Override
    public EccangPriceCardBindingLog getLatestBinding(Long priceCardId, Long warehouseId) {
        log.debug("获取最新的有效绑定记录，priceCardId: {}, warehouseId: {}", priceCardId, warehouseId);
        
        return this.getOne(new LambdaQueryWrapper<EccangPriceCardBindingLog>()
                .eq(EccangPriceCardBindingLog::getPriceCardId, priceCardId)
                .eq(EccangPriceCardBindingLog::getWarehouseId, warehouseId)
                .eq(EccangPriceCardBindingLog::getIsDeleted, 0)
                .orderByDesc(EccangPriceCardBindingLog::getCreatedTime)
                .last("LIMIT 1")
        );
    }
}
