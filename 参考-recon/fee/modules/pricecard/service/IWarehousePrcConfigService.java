package org.bsq.tms.fee.modules.pricecard.service;

import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePrcAddRequestDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePrcAddResponseDTO;

/**
 * 仓库价卡配置服务接口
 * 
 * @author TMS Team
 * @since 2025-10-24
 */
public interface IWarehousePrcConfigService {

    /**
     * 添加仓库价卡配置
     * 调用第三方接口：POST /open-api/prc-warehouse/add
     * 
     * @param requestDTO 添加配置请求参数
     * @return 添加配置响应结果
     */
    WarehousePrcAddResponseDTO addConfig(WarehousePrcAddRequestDTO requestDTO);

    /**
     * 禁用仓库价卡配置
     * 调用第三方接口：POST /open-api/prc-warehouse/disable
     * 
     * @param priceCardId 禁用配置请求参数
     * @return 禁用配置响应结果
     */
    void disableConfig(Long priceCardId);

    /**
     * 同步价卡配置到易仓
     * 查询价卡数据并调用易仓进行同步
     * 
     * @param priceCardId 价卡ID
     */
    void syncPriceCardToEccang(Long priceCardId);
}

