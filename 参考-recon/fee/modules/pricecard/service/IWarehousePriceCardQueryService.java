package org.bsq.tms.fee.modules.pricecard.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.bsq.tms.fee.modules.pricecard.domain.dto.PriceCardStatusUpdateParam;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardQueryParam;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCardDetailVO;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCardStatusUpdateResultVO;
import org.bsq.tms.fee.modules.pricecard.domain.vo.WarehousePriceCardListVO;

/**
 * 仓库价卡查询服务接口
 */
public interface IWarehousePriceCardQueryService {

    /**
     * 查询仓库价卡列表（分页）
     *
     * @param param 查询参数
     * @return 分页结果
     */
    IPage<WarehousePriceCardListVO> queryList(WarehousePriceCardQueryParam param);

    /**
     * 查询仓库价卡详情
     *
     * @param id 价卡ID
     * @return 价卡详情
     */
    PriceCardDetailVO queryDetail(Long id);

    /**
     * 批量更新仓库价卡状态
     *
     * @param param 更新参数
     * @return 更新结果
     */
    PriceCardStatusUpdateResultVO updateStatus(PriceCardStatusUpdateParam param);

}

