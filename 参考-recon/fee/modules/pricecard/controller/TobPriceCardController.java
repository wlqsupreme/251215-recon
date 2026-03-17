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
import org.bsq.tms.fee.modules.pricecard.service.IPriceCardService;
import org.bsq.tms.fee.modules.pricecard.service.ITobPriceCardItemBatchEditService;
import org.bsq.tms.fee.modules.pricecard.service.ITobPriceCardQueryService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

/**
 * TOB价卡查询管理 Controller
 */
@RestController
@RequestMapping("/priceCard/tob")
@Slf4j
@Tag(name = "TOB价卡管理", description = "TOB尾程价卡查询、列表、启用/禁用、导出功能")
public class TobPriceCardController {

    @Resource
    private ITobPriceCardQueryService tobPriceCardQueryService;

    @Resource
    private IPriceCardService priceCardService;

    @Resource
    private ICommonTaskInfoService commonTaskInfoService;

    @Resource
    private ITobPriceCardItemBatchEditService tobPriceCardItemBatchEditService;

    /**
     * TOB价卡分页列表
     *
     * @param param 查询参数
     * @return 分页结果
     */
    @Operation(
            operationId = "tobPriceCard_list",
            summary = "TOB价卡列表",
            description = "分页查询TOB价卡列表，支持价卡名称、价卡ID、服务商名称（精准/模糊）、FC code、状态等多条件搜索"
    )
    @PostMapping("/list")
    public Result<IPage<TobPriceCardListVO>> list(
            @Parameter(description = "查询参数", required = true)
            @Valid @RequestBody TobPriceCardQueryParam param) {
        log.info("查询TOB价卡列表 - 页码: {}, 每页: {}, 状态: {}",
                param.getPageNo(), param.getPageSize(), param.getStatus());
        try {
            IPage<TobPriceCardListVO> page = tobPriceCardQueryService.queryList(param);
            int recordSize = (page != null && page.getRecords() != null) ? page.getRecords().size() : 0;
            log.info("查询TOB价卡列表成功 - 总数: {}, 当前页记录数: {}", page.getTotal(), recordSize);
            return Result.ok(page);
        } catch (IllegalArgumentException e) {
            log.warn("查询TOB价卡列表失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("查询TOB价卡列表失败 - 参数: pageNo={}, pageSize={}",
                    param.getPageNo(), param.getPageSize(), e);
            return Result.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * TOB价卡分页列表
     *
     * @param param 查询参数
     * @return 分页结果
     */
    @Operation(
            operationId = "tobPriceCardItems_list",
            summary = "TOB价卡Items列表",
            description = "分页查询TOB价卡Item列表，支持FC Code List等条件搜索"
    )
    @PostMapping("/priceCardItemsList")
    public Result<IPage<TobPriceCardItemBatchEditParam.TobPriceCardItemParam>> toPriceCardItemList(
            @Parameter(description = "查询参数", required = true)
            @Valid @RequestBody TobPriceCardItemQueryParam param) {
        log.info("查询TOB价卡列表 - {}", JSON.toJSONString(param));
        try {
            IPage<TobPriceCardItemBatchEditParam.TobPriceCardItemParam> page = tobPriceCardQueryService.queryPriceCardItemList(param);
            log.info("查询TOB价卡Item列表成功 - 总数");
            return Result.ok(page);
        } catch (IllegalArgumentException e) {
            log.warn("查询TOB价卡Item列表失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("查询TOB价卡Item列表失败 - 参数: pageNo={}, pageSize={}",
                    param.getPageNo(), param.getPageSize(), e);
            return Result.error("系统繁忙，请稍后重试");
        }
    }


    /**
     * TOB价卡详情
     *
     * @param id 价卡ID
     * @return 价卡详情
     */
    @Operation(
            operationId = "tobPriceCard_detail",
            summary = "TOB价卡详情",
            description = "查看TOB价卡完整信息，包括基础信息、绑定的服务商、费用项明细"
    )
    @GetMapping("/detail")
    public Result<PriceCardDetailVO> detail(
            @Parameter(description = "价卡ID", required = true, example = "1")
            @RequestParam Long id) {
        log.info("查询TOB价卡详情 - ID: {}", id);
        try {
            PriceCardDetailVO detail = tobPriceCardQueryService.queryDetail(id);
            log.info("查询TOB价卡详情成功 - ID: {}, 费用项数: {}",
                    id, detail.getItems() != null ? detail.getItems().size() : 0);
            return Result.ok(detail);
        } catch (IllegalArgumentException e) {
            log.warn("查询TOB价卡详情失败（参数错误）- ID: {}, 原因: {}", id, e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("查询TOB价卡详情失败 - ID: {}", id, e);
            return Result.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * 批量更新TOB价卡状态
     *
     * @param param 更新参数
     * @return 更新结果
     */
    @Operation(
            operationId = "tobPriceCard_updateStatus",
            summary = "更新TOB价卡状态",
            description = "批量更新TOB价卡状态（-1:已废弃，0:不可用，1:启用中）。设置为不可用(0)时需要填写禁用原因。启用时会检查绑定的仓库是否已被其他已启用价卡占用。"
    )
    @PostMapping("/updateStatus")
    public Result<PriceCardStatusUpdateResultVO> updateStatus(
            @Parameter(description = "状态更新参数", required = true)
            @Valid @RequestBody PriceCardStatusUpdateParam param) {
        int idsSize = (param.getIds() != null) ? param.getIds().size() : 0;
        log.info("批量更新TOB价卡状态 - 数量: {}, 目标状态: {}", idsSize, param.getStatus());
        try {
            PriceCardStatusUpdateResultVO result = tobPriceCardQueryService.updateStatus(param);
            log.info("TOB价卡状态更新成功 - 成功: {}", result != null ? result.getSuccessCount() : 0);
            return Result.ok(result);
        } catch (IllegalArgumentException e) {
            log.warn("更新TOB价卡状态失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("更新TOB价卡状态失败 - 数量: {}, 状态: {}", idsSize, param.getStatus(), e);
            return Result.error("系统繁忙，请稍后重试");
        }
    }

    /**
     * 导出ToB尾程价卡详情
     * <p>
     * 改为异步任务模式，导出指定价卡的详情数据，包括：
     * 1. 价卡基本信息（价卡名称、ID、服务商名称、国家等）
     * 2. 费用项明细（起始仓FCcode、目的仓FC code、运输方式、发货模式、托盘类型、数量范围、价格等）
     * 3. 生成Excel文件并上传到OSS
     *
     * @param param 导出参数（包含价卡ID）
     */
    @Operation(
            operationId = "tobPriceCard_export",
            summary = "导出ToB尾程价卡详情",
            description = "导出指定ToB尾程价卡的详情数据，生成异步任务"
    )
    @PostMapping("/export")
    public Result<Long> export(
            @Parameter(description = "导出参数", required = true)
            @Valid @RequestBody PriceCardExportParam param) {

        log.info("接收到ToB尾程价卡详情导出请求, priceCardId: {}", param.getPriceCardId());

        try {
            // 设置价卡类型
            param.setCardType(PriceCardTypeEnum.TOB.getCode());

            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.TOB_PRICE_CARD_EXPORT.build());
            // 导出任务不需要源文件
            taskCreateVO.setOriginPath("");
            taskCreateVO.setOriginName("");
            taskCreateVO.setParamJson(JSON.toJSONString(param));

            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("ToB尾程价卡详情导出任务创建成功, taskId: {}", taskId);

            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建ToB尾程价卡详情导出任务失败", e);
            return Result.error("创建导出任务失败: " + e.getMessage());
        }
    }

    /**
     * 2B价卡试算接口
     *
     * @param request 试算请求参数
     * @return 试算结果
     */
    @Operation(summary = "2B价卡试算", description = "根据起始仓、目的仓、运输方式等参数计算配送费用")
    @PostMapping("/calculate")
    public Result<TobPriceCalculateResponse> tobCalculate(@RequestBody @Valid TobPriceCalculateRequest request) {
        try {
            log.info("开始2B价卡试算，起始仓: {}, 目的仓: {}, 运输方式: {}, 发货模式: {}, 数量: {}",
                    request.getOriginFcCode(),
                    request.getDestinationFcCode(),
                    request.getTransportMethod(),
                    request.getShippingMode(),
                    request.getQuantity());

            // 参数校验：如果发货模式为"按托"，托盘类型必填
            if ("按托".equals(request.getShippingMode()) &&
                    (request.getPalletType() == null || request.getPalletType().trim().isEmpty())) {
                return Result.error("发货模式为\"按托\"时，托盘类型不能为空");
            }

            // 调用service层进行试算
            TobPriceCalculateResponse response = priceCardService.tobCalculate(request);

            log.info("2B价卡试算完成，汇率: {}, 结果数量: {}",
                    response.getResultList() != null ? response.getResultList().size() : 0);

            return Result.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("2B价卡试算失败（参数错误）: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("2B价卡试算失败（系统异常）", e);
            return Result.error("2B价卡试算失败: " + e.getMessage());
        }
    }

    /**
     * 导出ToB尾程价卡试算结果
     * <p>
     * 改为异步任务模式，导出指定价卡的详情数据，包括：
     * 生成Excel文件并上传到OSS
     *
     * @param param 导出参数
     */
    @Operation(
            operationId = "tobPriceCard_result_export",
            summary = "导出ToB尾程价卡试算结果",
            description = "导出指定ToB尾程价卡的试算结果数据，生成异步任务"
    )
    @PostMapping("/exportResult")
    public Result<Long> resultExport(
            @Parameter(description = "导出参数", required = true)
            @RequestBody TobPriceCardResultParam param) {

        log.info("接收到ToB尾程价卡试算结果导出请求");

        try {
            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.TOB_PRICE_CARD_CALCULATE_EXPORT.build());
            // 导出任务不需要源文件
            taskCreateVO.setOriginPath("");
            taskCreateVO.setOriginName("");
            taskCreateVO.setParamJson(JSON.toJSONString(param.getResultList()));

            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("ToB尾程价卡详情导出任务创建成功, taskId: {}", taskId);

            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建ToB尾程价卡详情导出任务失败", e);
            return Result.error("创建导出任务失败: " + e.getMessage());
        }
    }

    /**
     * 新增价卡
     *
     * @param param 价卡信息
     * @return 处理结果
     */
    @Operation(summary = "新增价tob尾程价卡", operationId = "addTobPriceCardSingle")
    @PostMapping("/add")
    public Result<Long> addPriceCard(
            @Parameter(description = "价卡信息", required = true)
            @Valid @RequestBody PriceCardSaveParam param) {
        param.setCardType(PriceCardTypeEnum.TOB.getCode());
        return Result.ok(priceCardService.addPriceCard(param));
    }

    /**
     * 编辑价卡
     *
     * @param param 价卡信息
     * @return 处理结果
     */
    @Operation(summary = "编辑价卡", operationId = "editTobPriceCardSingle")
    @PostMapping("/update")
    public Result<String> updatePriceCard(
            @Parameter(description = "价卡信息", required = true)
            @Valid @RequestBody PriceCardSaveParam param) {
        param.setCardType(PriceCardTypeEnum.TOB.getCode());
        priceCardService.updatePriceCard(param, true);
        return Result.ok();
    }

    /**
     * 批量导入toB价卡费用项（Excel）
     *
     * @param param 导入参数
     * @return 任务ID
     */
    @Operation(
            summary = "批量导入toB价卡费用项",
            description = "通过Excel文件批量导入toB价卡费用项数据。" +
                    "Excel文件需包含以下列：起始仓FC code、目的仓FC code、运输方式、发货模式、托盘类型、" +
                    "数量范围、价格、币种、单位、生效日期",
            operationId = "importTobPriceCardItems"
    )
    @PostMapping("/item/import")
    public Result<Long> importTobPriceCardItems(@Valid @RequestBody TobPriceCardImportParam param) {

        log.info("接收到ToB价卡费用项批量导入请求, priceCardId: {}, filePath: {}",
                param.getPriceCardId(), param.getOssFilePath());

        try {
            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.TOB_PRICE_CARD_IMPORT.build());
            taskCreateVO.setOriginPath(param.getOssFilePath());
            taskCreateVO.setOriginName(param.getOriginFileName());
            taskCreateVO.setParamJson(JSON.toJSONString(param));

            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("ToB价卡费用项导入任务创建成功, taskId: {}", taskId);
            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建ToB价卡费用项导入任务失败, priceCardId: {}", param.getPriceCardId(), e);
            return Result.error("创建导入任务失败: " + e.getMessage());
        }
    }

    /**
     * 批量编辑toB价卡费用项
     *
     * @param param toB价卡费用项批量编辑参数
     * @return 处理结果
     */
    @Operation(
            summary = "批量编辑toB价卡费用项",
            description = "批量新增或更新toB价卡费用项。" +
                    "如果明细项包含ID则为更新，不包含ID则为新增。" +
                    "支持一次性提交多条费用项明细进行批量操作",
            operationId = "batchEditTobPriceCardItems"
    )
    @PostMapping("/item/batchEdit")
    public Result<String> batchEditTobPriceCardItems(
            @Parameter(description = "toB价卡费用项批量编辑参数", required = true)
            @Valid @RequestBody TobPriceCardItemBatchEditParam param) {

        log.info("接收到toB价卡费用项批量编辑请求，价卡ID: {}, 费用项数量: {}",
                param.getPriceCardId(), param.getItems() != null ? param.getItems().size() : 0);

        param.setCardType(PriceCardTypeEnum.TOB.getCode());

        try {
            // 执行批量编辑
            tobPriceCardItemBatchEditService.batchEditTobPriceCardItems(param);

            log.info("toB价卡费用项批量编辑成功，价卡ID: {}, 费用项数量: {}",
                    param.getPriceCardId(), param.getItems() != null ? param.getItems().size() : 0);

            return Result.OK("toB价卡费用项批量编辑成功");
        } catch (Exception e) {
            log.error("toB价卡费用项批量编辑失败 - 价卡ID: {}", param.getPriceCardId(), e);
            return Result.error("toB价卡费用项批量编辑失败: " + e.getMessage());
        }
    }

    /**
     * 删除价卡费用项
     *
     * @param param 价卡信息
     * @return 处理结果
     */
    @Operation(summary = "删除价卡费用项", operationId = "deleteTobPriceCardItems")
    @PostMapping("/item/batchDelete")
    public Result<String> deleteTobPriceCardItems(@Parameter(description = "价卡信息", required = true)
            @Valid @RequestBody PriceCardItemBatchDeleteParam param) {
        tobPriceCardItemBatchEditService.deleteItemsAndExpressions(param.getIds());
        return Result.ok();
    }
}

