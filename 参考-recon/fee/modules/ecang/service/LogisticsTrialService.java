package org.bsq.tms.fee.modules.ecang.service;

import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialRequestDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialResponseDTO;

/**
 * 物流试算服务接口
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
public interface LogisticsTrialService {

    /**
     * 调用第三方物流试算接口并保存数据
     * 
     * @param requestDTO 请求参数
     * @return 试算响应结果
     */
    LogisticsTrialResponseDTO calculateAndSave(LogisticsTrialRequestDTO requestDTO);

    /**
     * 仅调用第三方物流试算接口（不保存）
     * 
     * @param requestDTO 请求参数
     * @return 试算响应结果
     */
    LogisticsTrialResponseDTO calculate(LogisticsTrialRequestDTO requestDTO);
}

