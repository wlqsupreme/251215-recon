package org.bsq.tms.fee.modules.pricecard.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.pricecard.domain.entity.EccangPriceCardBindingLog;

/**
 * 易仓价卡绑定记录表 Service 接口
 */
public interface IEccangPriceCardBindingLogService extends IService<EccangPriceCardBindingLog> {

    /**
     * 软删除指定价卡和仓库的历史绑定记录
     * @param priceCardId 价卡ID
     * @param warehouseId 仓库ID
     */
    void softDeleteHistoryBindings(Long priceCardId, Long warehouseId);

    /**
     * 创建新的绑定记录
     * @param priceCardId 价卡ID
     * @param warehouseId 仓库ID
     * @param ecPriceCardId 易仓价卡ID
     * @return 绑定记录
     */
    EccangPriceCardBindingLog createBinding(Long priceCardId, Long warehouseId, Long ecPriceCardId);

    /**
     * 获取最新的有效绑定记录
     * @param priceCardId 价卡ID
     * @param warehouseId 仓库ID
     * @return 绑定记录
     */
    EccangPriceCardBindingLog getLatestBinding(Long priceCardId, Long warehouseId);
}
