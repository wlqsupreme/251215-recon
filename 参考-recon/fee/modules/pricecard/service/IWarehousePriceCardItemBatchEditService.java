package org.bsq.tms.fee.modules.pricecard.service;

import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardItemBatchEditParam;

import java.util.List;
import java.util.Set;

/**
 * 仓库价卡费用项批量编辑 Service 接口
 */
public interface IWarehousePriceCardItemBatchEditService {

    /**
     * 批量编辑仓库价卡费用项
     * 
     * @param param 批量编辑参数
     */
    void batchEditWarehousePriceCardItems(WarehousePriceCardItemBatchEditParam param);

    void deleteItemsAndExpressions(Set<Long> ids);
}

