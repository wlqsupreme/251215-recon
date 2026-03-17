package org.bsq.tms.fee.modules.pricecard.controller;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.enums.PriceCardTypeEnum;
import org.bsq.tms.fee.modules.pricecard.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.vo.*;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePriceCardQueryService;
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardService;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePrcConfigService;
import org.bsq.tms.fee.modules.pricecard.service.IWarehousePriceCardItemBatchEditService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;

/**
 * 仓库价卡查询管理 Controller
 */
@RestController
@RequestMapping("/priceCard/warehouse")
@Slf4j
@Tag(name = "仓库价卡管理", description = "仓库价卡查询、列表、启用/禁用、导出功能")
public class WarehousePriceCardController {

    @Resource
    private IWarehousePriceCardQueryService warehousePriceCardQueryService;

    @Resource
    private IPriceCardService priceCardService;

    @Resource
    private IWarehousePrcConfigService warehousePrcConfigService;

    @Resource
    private IWarehousePriceCardItemBatchEditService warehousePriceCardItemBatchEditService;

    @Resource
    private ICommonTaskInfoService commonTaskInfoService;

    /**
     * 仓库价卡分页列表
     *
     * @param param 查询参数
     * @return 分页结果
     */
    @Operation(
            operationId = "warehousePriceCard_list",
            summary = "仓库价卡列表",
            description = "分页查询仓库价卡列表，支持价卡名称、价卡ID、关联仓库（仓库编码或仓库名称）、状态等多条件搜索"
    )
    @PostMapping("/list")
    public Result<IPage<WarehousePriceCardListVO>> list(
            @Parameter(description = "查询参数", required = true)
            @Valid @RequestBody WarehousePriceCardQueryParam param) {
        log.info("查询仓库价卡列表 - 页码: {}, 每页: {}, 状态: {}",
                param.getPageNo(), param.getPageSize(), param.getStatus());
        try {
            IPage<WarehousePriceCardListVO> page = warehousePriceCardQueryService.queryList(param);
            int recordSize = (page != null && page.getRecords() != null) ? page.getRecords().size() : 0;
            log.info("查询仓库价卡列表成功 - 总数: {}, 当前页记录数: {}", page.getTotal(), recordSize);
            return Result.ok(page);
        } catch (IllegalArgumentException e) {
            log.warn("查询仓库价卡列表失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("查询仓库价卡列表失败 - 参数: pageNo={}, pageSize={}",
                    param.getPageNo(), param.getPageSize(), e);
            return Result.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * 仓库价卡详情
     *
     * @param id 价卡ID
     * @return 价卡详情
     */
    @Operation(
            operationId = "warehousePriceCard_detail",
            summary = "仓库价卡详情",
            description = "查看仓库价卡完整信息，包括基础信息、绑定的仓库、费用项明细"
    )
    @GetMapping("/detail")
    public Result<PriceCardDetailVO> detail(
            @Parameter(description = "价卡ID", required = true, example = "1")
            @RequestParam Long id) {
        log.info("查询仓库价卡详情 - ID: {}", id);
        try {
            PriceCardDetailVO detail = warehousePriceCardQueryService.queryDetail(id);
            log.info("查询仓库价卡详情成功 - ID: {}, 费用项数: {}",
                    id, detail.getItems() != null ? detail.getItems().size() : 0);
            return Result.ok(detail);
        } catch (IllegalArgumentException e) {
            log.warn("查询仓库价卡详情失败（参数错误）- ID: {}, 原因: {}", id, e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("查询仓库价卡详情失败 - ID: {}", id, e);
            return Result.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * 批量更新仓库价卡状态
     *
     * @param param 更新参数
     * @return 更新结果
     */
    @Operation(
            operationId = "warehousePriceCard_updateStatus",
            summary = "更新仓库价卡状态",
            description = "批量更新仓库价卡状态（-1:已废弃，0:不可用，1:启用中）。设置为不可用(0)时需要填写禁用原因。启用时会检查绑定的仓库是否已被其他已启用价卡占用。"
    )
    @PostMapping("/updateStatus")
    public Result<PriceCardStatusUpdateResultVO> updateStatus(
            @Parameter(description = "状态更新参数", required = true)
            @Valid @RequestBody PriceCardStatusUpdateParam param) {
        int idsSize = (param.getIds() != null) ? param.getIds().size() : 0;
        log.info("批量更新仓库价卡状态 - 数量: {}, 目标状态: {}", idsSize, param.getStatus());
        try {
            PriceCardStatusUpdateResultVO result = warehousePriceCardQueryService.updateStatus(param);
            log.info("仓库价卡状态更新成功 - 成功: {}", result != null ? result.getSuccessCount() : 0);
            return Result.ok(result);
        } catch (IllegalArgumentException e) {
            log.warn("更新仓库价卡状态失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("更新仓库价卡状态失败 - 数量: {}, 状态: {}", idsSize, param.getStatus(), e);
            return Result.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * 导出仓库价卡详情
     * <p>
     * 改为异步任务模式，导出指定价卡的详情数据，包括：
     * 1. 价卡基本信息（价卡名称、ID、国家、币种、关联仓库等）
     * 2. 费用项明细（费项分类、费用项、各种条件、收费金额等）
     * 3. 生成Excel文件并上传到OSS
     *
     * @param param 导出参数（包含价卡ID）
     */
    @Operation(
            operationId = "warehousePriceCard_export",
            summary = "导出仓库价卡详情",
            description = "导出指定仓库价卡的详情数据，生成异步任务"
    )
    @PostMapping("/export")
    public Result<Long> export(
            @Parameter(description = "导出参数", required = true)
            @Valid @RequestBody PriceCardExportParam param) {

        log.info("接收到仓库价卡详情导出请求, priceCardId: {}", param.getPriceCardId());

        try {
            // 设置价卡类型
            param.setCardType(PriceCardTypeEnum.WAREHOUSE.getCode());

            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.PRICE_CARD_EXPORT.build());
            // 导出任务不需要源文件
            taskCreateVO.setOriginPath("");
            taskCreateVO.setOriginName("");
            taskCreateVO.setParamJson(JSON.toJSONString(param));

            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("仓库价卡详情导出任务创建成功, taskId: {}", taskId);

            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建仓库价卡详情导出任务失败", e);
            return Result.error("创建导出任务失败: " + e.getMessage());
        }
    }

    /**
     * 新增价卡
     *
     * @param param 价卡信息
     * @return 处理结果
     */
    @Operation(summary = "新增价卡", operationId = "addWarehousePriceCardSingle")
    @PostMapping("/add")
    public Result<Long> addPriceCard(
            @Parameter(description = "价卡信息", required = true)
            @Valid @RequestBody PriceCardSaveParam param) {
        param.setCardType(PriceCardTypeEnum.WAREHOUSE.getCode());
        return Result.ok(priceCardService.addPriceCard(param));
    }

    /**
     * 编辑价卡
     *
     * @param param 价卡信息
     * @return 处理结果
     */
    @Operation(summary = "编辑价卡", operationId = "editWarehousePriceCardSingle")
    @PostMapping("/update")
    public Result<String> updatePriceCard(
            @Parameter(description = "价卡信息", required = true)
            @Valid @RequestBody PriceCardSaveParam param) {
        param.setCardType(PriceCardTypeEnum.WAREHOUSE.getCode());
        priceCardService.updatePriceCard(param, true);
        return Result.ok();
    }

    /**
     * 批量导入仓库价卡费用项（Excel）
     *
     * @param param 参数
     * @return 处理结果
     */
    @Operation(
            summary = "批量导入仓库价卡费用项",
            description = "通过Excel文件批量导入仓库价卡费用项数据。" +
                    "Excel文件需包含以下列：费项分类、费用项、入库属性、国际运输方式、入库方式、库存类型、派送方式、订单属性、" +
                    "计算公式、收费金额1、计费单位1、收费金额2、计费单位2、封顶费、是否参与分仓分渠道",
            operationId = "importWarehousePriceCardItems"
    )
    @PostMapping("/item/import")
    public Result<Long> importWarehousePriceCardItems(@Valid @RequestBody WarehousePriceCardImportParam param) {

        log.info("接收到仓库价卡费用项批量导入请求, ossFilePath: {}, originFileName: {}",
                param.getOssFilePath(), param.getOriginFileName());
        try {
            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.PRICE_CARD_IMPORT.build());
            taskCreateVO.setOriginPath(param.getOssFilePath());
            taskCreateVO.setOriginName(param.getOriginFileName());
            taskCreateVO.setParamJson(JSON.toJSONString(param));
            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("批量导入仓库价卡费用项导入任务创建成功, taskId: {}", taskId);
            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建批量导入仓库价卡费用项导入任务失败", e);
            return Result.error("创建导入任务失败: " + e.getMessage());
        }
    }

    /**
     * 批量编辑仓库价卡费用项
     *
     * @param param 仓库价卡费用项批量编辑参数
     * @return 处理结果
     */
    @Operation(
            summary = "批量编辑仓库价卡费用项",
            description = "批量新增或更新仓库价卡费用项。" +
                    "如果明细项包含ID则为更新，不包含ID则为新增。" +
                    "支持一次性提交多条费用项明细进行批量操作",
            operationId = "batchEditWarehousePriceCardItems"
    )
    @PostMapping("/item/batchEdit")
    public Result<String> batchEditWarehousePriceCardItems(
            @Parameter(description = "仓库价卡费用项批量编辑参数", required = true)
            @Valid @RequestBody WarehousePriceCardItemBatchEditParam param) {

        int itemSize = (param.getItems() != null) ? param.getItems().size() : 0;
        log.info("接收到仓库价卡费用项批量编辑请求，价卡ID: {}, 费用项数量: {}",
                param.getPriceCardId(), itemSize);

        param.setCardType(PriceCardTypeEnum.WAREHOUSE.getCode());

        try {
            warehousePriceCardItemBatchEditService.batchEditWarehousePriceCardItems(param);
            log.info("仓库价卡费用项批量编辑成功，价卡ID: {}, 费用项数量: {}", param.getPriceCardId(), itemSize);
            return Result.OK("仓库价卡费用项批量编辑成功");
        } catch (IllegalArgumentException e) {
            log.warn("仓库价卡费用项批量编辑失败（参数错误）- 价卡ID: {}, 原因: {}", param.getPriceCardId(), e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("仓库价卡费用项批量编辑失败，价卡ID: {}", param.getPriceCardId(), e);
            return Result.error("仓库价卡费用项批量编辑失败: " + e.getMessage());
        }
    }

    /**
     * 价格计算接口
     *
     * @param request 计算请求参数
     * @return 计算结果
     */
    @Operation(summary = "仓库价卡计算", description = "根据输入参数计算各项费用")
    @PostMapping("/calculate")
    public Result<PriceCalculateResponse> calculate(@RequestBody @Valid PriceCalculateRequest request) {
        try {
            log.info("开始价格计算，请求参数: {}", JSON.toJSONString(request));

            // TODO: 调用service层进行费用计算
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

    /**
     * 价格计算接口
     *
     * @param request 计算请求参数
     * @return 计算结果
     */
    @Operation(summary = "批量item仓库价卡计算", description = "根据输入参数计算各项费用")
    @PostMapping("/calculateWithItems")
    public Result<PriceCalculateWithItemsResponse> calculateWithItems(@RequestBody @Valid PriceCalculateWithItemsRequest request) {
        try {
            log.info("开始价格计算，请求参数: {}", JSON.toJSONString(request));

            PriceCalculateWithItemsResponse response = priceCardService.calculateWithItems(request);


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

    /**
     * model查询接口
     * @return 返回
     */
    @Operation(summary = "model查询接口", description = "查询全部model信息")
    @GetMapping("/queryModelInfo")
    public Result<List<ModelInfoDTO>> queryModelInfo(@RequestParam(required = false) String model) {
        try {
            log.info("开始查询Model信息，请求参数：无");
            List<ModelInfoDTO> modelInfoDTOS = priceCardService.queryModel(model);
            return Result.ok(modelInfoDTOS);
        } catch (Exception e) {
            log.error("查询Model信息失败（系统异常）", e);
            return Result.error("查询Model信息失败: " + e.getMessage());
        }
    }

    /**
     * @return 返回
     */
    @GetMapping("/syncPriceCardToEccang")
    public Result<List<ModelInfoDTO>> syncPriceCardToEccang(@RequestParam Long priceCardId) {
        try {
            warehousePrcConfigService.syncPriceCardToEccang(priceCardId);
            return Result.ok();
        } catch (Exception e) {
            log.error("同步价卡配置到易仓（系统异常）", e);
            return Result.error("同步价卡配置到易仓: " + e.getMessage());
        }
    }

    /**
     * 删除价卡费用项
     *
     * @param param 价卡信息
     * @return 处理结果
     */
    @Operation(summary = "删除价卡费用项", operationId = "deleteTocPriceCardItems")
    @PostMapping("/item/batchDelete")
    public Result<String> deleteTobPriceCardItems(@Parameter(description = "价卡信息", required = true)
                                                  @Valid @RequestBody PriceCardItemBatchDeleteParam param) {
        warehousePriceCardItemBatchEditService.deleteItemsAndExpressions(new HashSet<>(param.getIds()));
        return Result.ok();
    }
}

