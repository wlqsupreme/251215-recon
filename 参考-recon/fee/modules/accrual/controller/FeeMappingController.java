package org.bsq.tms.fee.modules.accrual.controller;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingListVO;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

/**
 * 费用映射管理 Controller
 *
 * @author tms
 * @since 2025-11-18
 */
@Slf4j
@RestController
@RequestMapping("/accrual/fee-mapping")
@Tag(name = "费用映射管理", description = "费用映射列表、新建、编辑、详情、状态更新、批量导入接口")
public class FeeMappingController {

    @Resource
    private IFeeMappingService feeMappingService;

    @Resource
    private ICommonTaskInfoService commonTaskInfoService;

    /**
     * 费用映射分页列表
     */
    @PostMapping("/list")
    @Operation(
            operationId = "feeMapping_list",
            summary = "费用映射列表",
            description = "分页查询费用映射列表，支持服务商、收费项目、费用名称、单位、状态等多条件搜索"
    )
    public Result<IPage<FeeMappingListVO>> list(
            @Parameter(description = "查询参数", required = true)
            @Valid @RequestBody FeeMappingListQueryParam param) {
        log.info("查询费用映射列表 - 页码: {}, 每页: {}, 状态: {}", 
                param.getPageNo(), param.getPageSize(), param.getStatus());
        try {
            IPage<FeeMappingListVO> result = feeMappingService.pageList(param);
            log.info("费用映射列表查询成功 - 总数: {}", result.getTotal());
            return Result.OK(result);
        } catch (Exception e) {
            log.error("查询费用映射列表失败", e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 新建费用映射
     */
    @PostMapping("/create")
    @Operation(
            operationId = "feeMapping_create",
            summary = "新建费用映射",
            description = "创建新的费用映射配置"
    )
    public Result<Long> create(
            @Parameter(description = "新建参数", required = true)
            @Valid @RequestBody FeeMappingCreateParam param) {
        log.info("开始新建费用映射 - 服务商ID: {}, 收费项目: {}", param.getSpCode(), param.getChargeItem());
        try {
            Long id = feeMappingService.createFeeMapping(param);
            log.info("费用映射新建成功 - ID: {}", id);
            return Result.OK(id);
        } catch (IllegalArgumentException e) {
            log.warn("新建费用映射失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("新建费用映射失败", e);
            return Result.error("新建失败：" + e.getMessage());
        }
    }

    /**
     * 编辑费用映射
     */
    @PostMapping("/update")
    @Operation(
            operationId = "feeMapping_update",
            summary = "编辑费用映射",
            description = "编辑已有的费用映射配置"
    )
    public Result<Void> update(
            @Parameter(description = "编辑参数", required = true)
            @Valid @RequestBody FeeMappingUpdateParam param) {
        log.info("开始编辑费用映射 - ID: {}", param.getId());
        try {
            feeMappingService.updateFeeMapping(param);
            log.info("费用映射编辑成功 - ID: {}", param.getId());
            return Result.OK();
        } catch (IllegalArgumentException e) {
            log.warn("编辑费用映射失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("编辑费用映射失败 - ID: {}", param.getId(), e);
            return Result.error("编辑失败：" + e.getMessage());
        }
    }

    /**
     * 费用映射详情
     */
    @GetMapping("/detail")
    @Operation(
            operationId = "feeMapping_detail",
            summary = "费用映射详情",
            description = "根据ID查询费用映射详情"
    )
    public Result<FeeMappingDetailVO> detail(
            @Parameter(description = "费用映射ID", required = true)
            @RequestParam("id") Long id) {
        log.info("查询费用映射详情 - ID: {}", id);
        try {
            FeeMappingDetailVO detail = feeMappingService.getDetail(id);
            log.info("费用映射详情查询成功 - ID: {}", id);
            return Result.OK(detail);
        } catch (IllegalArgumentException e) {
            log.warn("查询费用映射详情失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("查询费用映射详情失败 - ID: {}", id, e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 批量更新费用映射状态
     */
    @PostMapping("/updateStatus")
    @Operation(
            operationId = "feeMapping_updateStatus",
            summary = "更新费用映射状态",
            description = "批量更新费用映射状态（0:不可用，1:启用中）"
    )
    public Result<Void> updateStatus(
            @Parameter(description = "状态更新参数", required = true)
            @Valid @RequestBody FeeMappingStatusUpdateParam param) {
        int idsSize = (param.getIds() != null) ? param.getIds().size() : 0;
        log.info("批量更新费用映射状态 - 数量: {}, 目标状态: {}", idsSize, param.getStatus());
        try {
            feeMappingService.updateStatus(param);
            log.info("费用映射状态更新成功 - 数量: {}", idsSize);
            return Result.OK();
        } catch (IllegalArgumentException e) {
            log.warn("更新费用映射状态失败（参数错误）- 原因: {}", e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("更新费用映射状态失败 - 数量: {}, 状态: {}", idsSize, param.getStatus(), e);
            return Result.error("状态更新失败：" + e.getMessage());
        }
    }

    /**
     * 批量导入费用映射（Excel）
     *
     * @param param 导入参数
     * @return 任务ID
     */
    @PostMapping("/import")
    @Operation(
            operationId = "feeMapping_import",
            summary = "批量导入费用映射",
            description = "通过Excel文件批量导入费用映射数据。" +
                    "Excel文件需包含以下列：*易仓服务商、收费项目、费用名称、单位、" +
                    "BSQ费用大类、BSQ费用中类、BSQ费用计提最小维度、BSQ财务分类最小维度"
    )
    public Result<Long> importFeeMapping(
            @Parameter(description = "导入参数", required = true)
            @Valid @RequestBody FeeMappingImportParam param) {
        log.info("接收到费用映射批量导入请求, ossFilePath: {}, originFileName: {}",
                param.getOssFilePath(), param.getOriginFileName());
        try {
            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_MAPPING_IMPORT.build());
            taskCreateVO.setOriginPath(param.getOssFilePath());
            taskCreateVO.setOriginName(param.getOriginFileName());
            taskCreateVO.setParamJson(JSON.toJSONString(param));
            
            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("批量导入费用映射任务创建成功, taskId: {}", taskId);
            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建批量导入费用映射任务失败", e);
            return Result.error("创建导入任务失败: " + e.getMessage());
        }
    }

    /**
     * 导出费用映射数据
     * <p>
     * 异步任务模式，根据查询条件导出费用映射数据，包括：
     * 1. 服务商、收费项目、费用名称、单位
     * 2. BSQ费用分类（大类、中类、最小维度）
     * 3. BSQ财务分类
     * 4. 生成Excel文件并上传到OSS
     *
     * @param param 导出参数（查询条件）
     * @return 任务ID
     */
    @PostMapping("/export")
    @Operation(
            operationId = "feeMapping_export",
            summary = "导出费用映射数据",
            description = "根据查询条件导出费用映射数据，生成异步任务"
    )
    public Result<Long> exportFeeMapping(
            @Parameter(description = "导出参数", required = true)
            @Valid @RequestBody FeeMappingExportParam param) {
        log.info("接收到费用映射导出请求, status: {}, serviceId: {}",
                param.getStatus(), param.getSpCode());
        try {
            // 构建TaskCreateVO
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_MAPPING_EXPORT.build());
            // 导出任务不需要源文件
            taskCreateVO.setOriginPath("");
            taskCreateVO.setOriginName("");
            taskCreateVO.setParamJson(JSON.toJSONString(param));

            // 调用tms-common的createTask服务
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            log.info("费用映射导出任务创建成功, taskId: {}", taskId);

            return Result.OK(taskId);
        } catch (Exception e) {
            log.error("创建费用映射导出任务失败", e);
            return Result.error("创建导出任务失败: " + e.getMessage());
        }
    }
}
