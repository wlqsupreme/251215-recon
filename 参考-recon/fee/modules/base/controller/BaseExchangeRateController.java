package org.bsq.tms.fee.modules.base.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.base.domain.entity.BaseExchangeRate;
import org.bsq.tms.fee.modules.base.service.IBaseExchangeRateService;
import org.bsq.tms.fee.modules.pricecard.validator.TobPriceCardValidator;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.vo.DictModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 汇率 Controller
 */
@Slf4j
@RestController
@RequestMapping("/exchangeRate")
@Tag(name = "汇率管理", description = "汇率管理相关接口")
public class BaseExchangeRateController {

    @Resource
    private IBaseExchangeRateService baseExchangeRateService;
    @Resource
    private DictHandler dictHandler;

    /**
     * 查询最新生效的汇率
     */
    @GetMapping("/latest")
    @Operation(summary = "查询最新生效汇率", description = "根据基本货币和交易货币查询当前最新生效的汇率")
    public Result<BaseExchangeRate> getLatestEffectiveRate(
            @Parameter(description = "基本货币", required = true, example = "USD")
            @RequestParam String baseCurrency,
            
            @Parameter(description = "交易货币", required = true, example = "CAD")
            @RequestParam String transactionCurrency) {
        
        log.info("查询最新生效汇率，基本货币: {}, 交易货币: {}", baseCurrency, transactionCurrency);
        BaseExchangeRate rate = baseExchangeRateService.getLatestEffectiveRate(baseCurrency, transactionCurrency);
        
        if (rate == null) {
            return Result.error("未找到对应的汇率信息");
        }
        
        return Result.OK(rate);
    }

    @GetMapping("/testDict")
    @Operation(summary = "查询字典", description = "查询字典", operationId = "testDict")
    public Result<Map<String, List<DictModel>>> dict() {
        Map<String, List<DictModel>> result = dictHandler.queryDictItemsByCodeList(TobPriceCardValidator.DICT_CODES);
        System.out.println(result);
        List<DictModel> dictModels = dictHandler.queryDictItemsByCode(TobPriceCardValidator.DICT_CURRENT);
        System.out.println(dictModels);
        Map<String, Map<String, String>> dictCodeToItemTextToValue = dictHandler.queryDictCodeToItemTextToValueByCodeList(TobPriceCardValidator.DICT_CODES);
        System.out.println(dictCodeToItemTextToValue);
        Map<String, Set<String>> dictCodeToItemTexts = dictHandler.queryDictCodeToItemTextsByCodeList(TobPriceCardValidator.DICT_CODES);
        System.out.println(dictCodeToItemTexts);
        Map<String, Set<String>> dictCodeToItemValues =  dictHandler.queryDictCodeToItemValuesByCodeList(TobPriceCardValidator.DICT_CODES);
        System.out.println(dictCodeToItemValues);
        Map<String, Map<String, String>> dictCodeToItemValueToText = dictHandler.queryDictCodeToItemValueToTextByCodeList(TobPriceCardValidator.DICT_CODES);
        System.out.println(dictCodeToItemValueToText);
        Map<String, Map<String, String>> map = new HashMap<>();
        Map<String, String> dictItem = new HashMap<>();
        dictItem.put("add", "添加");
        dictItem.put("update", "更新");
        map.put("test_add_dict_item", dictItem);
        int count = dictHandler.addDictItem(map);
        System.out.println("添加字段 count:" + count);

        return Result.OK(result);
    }
}

