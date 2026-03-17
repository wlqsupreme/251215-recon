package org.bsq.tms.fee.modules.pricecard.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.bsq.tms.fee.modules.pricecard.domain.dto.PriceCardStatusUpdateParam;
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardItemBatchEditParam;
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardItemQueryParam;
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardQueryParam;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCardDetailVO;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCardStatusUpdateResultVO;
import org.bsq.tms.fee.modules.pricecard.domain.vo.TobPriceCardListVO;

/**
 * TOB价卡查询服务接口
 */
public interface ITobPriceCardQueryService {

    /**
     * 查询TOB价卡列表（分页）
     *
     * @param param 查询参数
     * @return 分页结果
     */
    IPage<TobPriceCardListVO> queryList(TobPriceCardQueryParam param);

    /**
     * 查询TOB价卡详情
     *
     * @param id 价卡ID
     * @return 价卡详情
     */
    PriceCardDetailVO queryDetail(Long id);

    /**
     * 查询tob价卡item列表
     * @param param
     * @return
     */
    IPage<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> queryPriceCardItemList(TobPriceCardItemQueryParam param);

    /**
     * 批量更新TOB价卡状态
     *
     * @param param 更新参数
     * @return 更新结果
     */
    PriceCardStatusUpdateResultVO updateStatus(PriceCardStatusUpdateParam param);
}

