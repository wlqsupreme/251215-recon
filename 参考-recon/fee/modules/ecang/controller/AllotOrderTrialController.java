package org.bsq.tms.fee.modules.ecang.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.ecang.service.AllotOrderTrialService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/allotOrderTrial")
@Tag(name = "易仓分仓试算结果测试接口", description = "易仓分仓试算结果测试接口")
public class AllotOrderTrialController {

    @Resource
    private AllotOrderTrialService allotOrderTrialService;

    @GetMapping("/queryAllotOrderTrial")
    @Operation(summary = "易仓分仓试算结果查询", description = "易仓分仓试算结果查询")
    public Result<String> getAllotOrderTrial(){
        allotOrderTrialService.pullEcangAllotOrderTrialResult(null, null, null, 0);
        return Result.ok("success");
    }
}
