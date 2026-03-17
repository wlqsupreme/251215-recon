package org.bsq.tms.fee.modules.pricecard.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardConditionDict;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardConditionDictService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 价卡计费条件字典 Controller
 */
@RestController
@RequestMapping("/priceCardConditionDict")
@Slf4j
@Tag(name = "价卡计费条件字典管理")
public class PriceCardConditionDictController {

    @Resource
    private IPriceCardConditionDictService priceCardConditionDictService;

    /**
     * 查询所有启用的计费条件字典列表
     */
    @Operation(summary = "查询所有启用的计费条件字典列表", description = "获取所有启用状态的计费条件字典数据", operationId = "priceCardConditionDictList")
    @GetMapping("/list")
    public Result<List<PriceCardConditionDict>> list() {
        List<PriceCardConditionDict> list = priceCardConditionDictService.listAllEnabled();
        return Result.OK(list);
    }

    /**
     * 根据条件编码查询计费条件字典
     */
    @Operation(
            operationId = "priceCardConditionDict_getByCode",
            summary = "根据条件编码查询计费条件字典",
            description = "根据条件编码查询单个计费条件字典信息"
    )
    @GetMapping("/getByCode")
    public Result<PriceCardConditionDict> getByCode(
            @Parameter(description = "条件编码", required = true, example = "containerType")
            @RequestParam("conditionCode") String conditionCode) {

        log.info("根据条件编码查询计费条件字典，conditionCode: {}", conditionCode);

        PriceCardConditionDict dict = priceCardConditionDictService.getByConditionCode(conditionCode);

        if (dict == null) {
            log.warn("未找到对应的计费条件字典，conditionCode: {}", conditionCode);
            return Result.error("未找到对应的计费条件字典");
        }

        return Result.OK(dict);
    }

    /**
     * 清除计费条件字典缓存
     */
    @Operation(
            operationId = "priceCardConditionDict_clearCache",
            summary = "清除计费条件字典缓存",
            description = "清除Redis中的计费条件字典相关缓存，用于数据更新后刷新缓存"
    )
    @PostMapping("/clearCache")
    public Result<String> clearCache() {
        log.info("清除计费条件字典缓存");
        
        try {
            priceCardConditionDictService.clearCache();
            return Result.OK("缓存清除成功");
        } catch (Exception e) {
            log.error("清除计费条件字典缓存失败", e);
            return Result.error("缓存清除失败: " + e.getMessage());
        }
    }

    /**
     * 批量查询计费条件字典
     */
    @Operation(
            operationId = "priceCardConditionDict_listByCodes",
            summary = "批量查询计费条件字典",
            description = "根据多个条件编码批量查询计费条件字典信息"
    )
    @GetMapping("/listByCodes")
    public Result<Map<String, List<PriceCardConditionDict>>> listByCodes(
            @Parameter(description = "条件编码列表（逗号分隔）", required = true, example = "containerType,boxCount,skuKinds")
            @RequestParam("conditionCodes") String conditionCodes) {

        log.info("批量查询计费条件字典，conditionCodes: {}", conditionCodes);

        String[] codes = conditionCodes.split(",");
        List<String> codeList = List.of(codes);

        Map<String, List<PriceCardConditionDict>> list = priceCardConditionDictService.listByConditionCodes(codeList);

        log.info("批量查询完成，共 {} 条计费条件字典数据", list.size());
        return Result.OK(list);
    }
}


