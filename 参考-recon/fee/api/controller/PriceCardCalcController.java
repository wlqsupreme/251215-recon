package org.bsq.tms.fee.api.controller;

import com.alibaba.fastjson.JSON;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateRequest;
import org.bsq.tms.fee.modules.pricecard.domain.vo.PriceCalculateResponse;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardService;
import org.jeecg.common.api.vo.Result;
import org.jeecg.config.shiro.IgnoreAuth;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author: William
 * @description:
 * @date: 2025/12/24
 */
@Slf4j
@Tag(name = "价卡api")
@RestController
@RequestMapping("/api/priceCard")
public class PriceCardCalcController {

    @Resource
    private IPriceCardService priceCardService;

    /**
     * 价格计算接口
     *
     * @param request 计算请求参数
     * @return 计算结果
     */
    @IgnoreAuth
    @Operation(summary = "仓库价卡计算", description = "根据输入参数计算各项费用", operationId = "apiTocPriceCardCalculate")
    @PostMapping("/calculate")
    public Result<PriceCalculateResponse> calculate(@RequestBody @Valid PriceCalculateRequest request) {
        try {
            log.info("开始价格计算，请求参数: {}", JSON.toJSONString(request));

            PriceCalculateResponse response = priceCardService.calculate(request);


            log.info("价格计算完成，总费用(本币): {}, 总费用(外币): {}",
                    response.getTotalFee().getLocalTotalAmount(),
                    response.getTotalFee().getForeignTotalAmount());

            return Result.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("价格计算失败（参数错误）: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("价格计算失败（系统异常）", e);
            return Result.error("价格计算失败: " + e.getMessage());
        }
    }
}
