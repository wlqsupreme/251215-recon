package org.bsq.tms.fee.modules.ecang.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialRequestDTO;
import org.bsq.tms.fee.modules.ecang.domain.dto.LogisticsTrialResponseDTO;
import org.bsq.tms.fee.modules.ecang.service.LogisticsTrialService;
import org.jeecg.common.api.vo.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 物流试算控制器
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Slf4j
@RestController
@RequestMapping("/api/logistics/trial")
@Tag(name = "易仓接口调用", description = "开放易仓接口调用")
public class LogisticsTrialController {

    @Autowired
    private LogisticsTrialService logisticsTrialService;

    /**
     * 物流试算并保存数据
     */
    @PostMapping("/calculateAndSave")
    @Operation(summary = "物流试算并保存", description = "根据物流订单信息进行费用试算，并将试算结果保存到数据库")
    public Result<LogisticsTrialResponseDTO> calculateAndSave(@RequestBody LogisticsTrialRequestDTO requestDTO) {
        log.info("开始物流试算并保存，客户编号：{}，产品代码：{}", 
            requestDTO.getCustomerNo(), requestDTO.getProductCode());
        
        LogisticsTrialResponseDTO responseDTO = logisticsTrialService.calculateAndSave(requestDTO);
        
        return Result.OK(responseDTO);
    }

}

