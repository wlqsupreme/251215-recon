package org.bsq.tms.fee.modules.pricecard.service;

import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardItemBatchEditParam;

import java.util.List;

/**
 * ToB价卡费用项批量编辑 Service接口
 */
public interface ITobPriceCardItemBatchEditService {

    /**
     * 批量编辑ToB价卡费用项
     *
     * @param param 批量编辑参数
     */
    void batchEditTobPriceCardItems(TobPriceCardItemBatchEditParam param);

    /**
     * 批量删除ToB价卡费用项及关联的表达式
     *
     * @param itemIdsToDelete 批量删除的ToB价卡费用项ID
     */
    void deleteItemsAndExpressions(List<Long> itemIdsToDelete);
}

