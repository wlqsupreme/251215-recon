package org.bsq.tms.fee.modules.accrual.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryExportRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryImportRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryInvalidRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryParticipateRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntryReaccrualRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.ManualEntrySaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryListVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.ManualEntryBizInfoVO;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualManualEntryAppService;
import org.jeecg.common.api.vo.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 费用补录接口
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/accrual/manual-entry")
@Tag(name = "费用补录管理", description = "费用补录列表、详情、补录、参与计提、导入、导出")
public class FeeAccrualManualEntryController {

    private final FeeAccrualManualEntryAppService manualEntryAppService;

    @PostMapping("/page")
    @Operation(summary = "费用补录单分页查询", operationId = "manualEntry_page")
    public Result<IPage<ManualEntryListVO>> page(@Valid @RequestBody ManualEntryQueryRequest request) {
        return Result.ok(manualEntryAppService.pageManualEntries(request));
    }

    @PostMapping("/reaccrual")
    @Operation(summary = "费用补录重新计提", operationId = "manualEntry_reaccrual")
    public Result<Void> reaccrual(@Valid @RequestBody ManualEntryReaccrualRequest request) {
        manualEntryAppService.reaccrual(request);
        return Result.ok();
    }

    @PostMapping("/save")
    @Operation(summary = "新建费用补录单", operationId = "manualEntry_save")
    public Result<Long> save(@Valid @RequestBody ManualEntrySaveRequest request) {
        return Result.ok(manualEntryAppService.createManualEntry(request));
    }

    @PostMapping("/update")
    @Operation(summary = "编辑费用补录单", operationId = "manualEntry_update")
    public Result<Void> update(@Valid @RequestBody ManualEntrySaveRequest request) {
        manualEntryAppService.updateManualEntry(request);
        return Result.ok();
    }

    @GetMapping("/detail")
    @Operation(summary = "查询费用补录单详情", operationId = "manualEntry_detail")
    public Result<ManualEntryDetailVO> detail(
            @Parameter(description = "补录单ID", required = true) @RequestParam Long entryId) {
        return Result.ok(manualEntryAppService.queryDetail(entryId));
    }

    @PostMapping("/participate")
    @Operation(summary = "费用补录单参与计提", operationId = "manualEntry_participate")
    public Result<Void> participate(@Valid @RequestBody ManualEntryParticipateRequest request) {
        manualEntryAppService.participateAccrual(request);
        return Result.ok();
    }

    @PostMapping("/invalid")
    @Operation(summary = "费用补录单失效", operationId = "manualEntry_invalid")
    public Result<Void> invalid(@Valid @RequestBody ManualEntryInvalidRequest request) {
        manualEntryAppService.invalidManualEntry(request);
        return Result.ok();
    }

    @PostMapping("/import")
    @Operation(summary = "导入费用补录", operationId = "manualEntry_import")
    public Result<Long> importTask(@Valid @RequestBody ManualEntryImportRequest request) {
        return Result.ok(manualEntryAppService.submitImportTask(request));
    }

    @PostMapping("/export")
    @Operation(summary = "导出费用补录", operationId = "manualEntry_export")
    public Result<Long> exportTask(@Valid @RequestBody ManualEntryExportRequest request) {
        return Result.ok(manualEntryAppService.submitExportTask(request));
    }

    @GetMapping("/queryBizInfo")
    @Operation(summary = "根据业务单号查询业务信息", operationId = "manualEntry_bizInfo")
    public Result<ManualEntryBizInfoVO> queryBizInfo(
            @Parameter(description = "系统业务单号", required = true) @RequestParam String businessCode) {
        return Result.ok(manualEntryAppService.queryBizInfo(businessCode));
    }

}

