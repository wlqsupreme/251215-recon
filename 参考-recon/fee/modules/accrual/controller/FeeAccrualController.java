package org.bsq.tms.fee.modules.accrual.controller;

import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualPageVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualSnapshotDetailVO;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualAppService;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualListConfigAppService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 费用计提控制器
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/accrual/snapshot")
@Tag(name = "费用计提管理", description = "计提任务创建、状态同步、列表、详情、重新计提、导出")
public class FeeAccrualController {

    private final FeeAccrualAppService feeAccrualAppService;

    @PostMapping("/task")
    @Operation(summary = "创建计提任务", operationId = "accrual_task_create")
    public Result<String> createTask(@Valid @RequestBody AccrualTaskCreateRequest request) {
        return Result.ok(feeAccrualAppService.createTask(request));
    }

    @PostMapping("/task/status")
    @Operation(summary = "计提任务状态回调", operationId = "accrual_task_status")
    public Result<Void> updateTaskStatus(@Valid @RequestBody AccrualTaskStatusCallbackRequest request) {
        feeAccrualAppService.updateTaskStatus(request);
        return Result.ok();
    }

    @PostMapping("/page")
    @Operation(summary = "计提快照分页查询", operationId = "accrual_snapshot_page")
    public Result<AccrualPageVO> page(@Valid @RequestBody AccrualSnapshotQueryRequest request) {
        return Result.ok(feeAccrualAppService.pageSnapshots(request));
    }

    @GetMapping("/detail")
    @Operation(summary = "计提快照详情查询", operationId = "accrual_snapshot_detail")
    public Result<AccrualSnapshotDetailVO> detail(
        @Parameter(description = "快照ID") @RequestParam Long accrualId) {
        return Result.ok(feeAccrualAppService.querySnapshotDetail(accrualId));
    }

    @PostMapping("/reaccrual")
    @Operation(summary = "重新计提", operationId = "accrual_reaccrual")
    public Result<Void> reAccrual(@Valid @RequestBody AccrualReAccrualRequest request) {
        feeAccrualAppService.reaccrual(request);
        return Result.ok();
    }

    @PostMapping("/export")
    @Operation(summary = "计提结果导出", operationId = "accrual_export")
    public Result<Long> export(@Valid @RequestBody AccrualExportRequest request) {
        return Result.ok(feeAccrualAppService.submitExportTask(request));
    }

    @PostMapping("/last_updateTime")
    @Operation(summary = "获取费用计提列表最后更新时间", operationId = "accrual_list_last_updateTime")
    public Result<String> queryLastUpdateTime() {
        return Result.ok(feeAccrualAppService.queryLastUpdateTime());
    }

    @PostMapping("/waiting/export")
    @Operation(summary = "费用待计提/IMS原始数据导出", operationId = "accrual_waiting_export")
    public Result<Long> exportWaiting(@Valid @RequestBody FeeWaitingAccrualExportQueryRequest request) {
        return Result.ok(feeAccrualAppService.submitWaitingAccrualExportTask(request));
    }
}


