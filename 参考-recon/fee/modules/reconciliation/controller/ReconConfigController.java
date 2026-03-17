package org.bsq.tms.fee.modules.reconciliation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.*;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.*;
import org.bsq.tms.fee.modules.reconciliation.service.ReconConfigAppService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDiffFlagService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconNoteService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconPageAppService;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.online.config.exception.BusinessException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 对账配置接口（对账单号映射、差异阈值）
 */
@Slf4j
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/recon/config")
@Tag(name = "对账配置", description = "对账单号映射、差异阈值配置")
public class ReconConfigController {

    // 配置相关服务
    private final ReconConfigAppService reconConfigAppService;

    // 对账相关服务
    private final ReconNoteService reconNoteService;
    private final ReconDiffFlagService reconDiffFlagService;
    private final ReconPageAppService reconPageAppService;

    @GetMapping("/billno-default")
    @Operation(summary = "查询默认对账单号配置", operationId = "recon_config_billNo_default")
    public Result<ReconBillNoConfigVO> loadDefaultBillNoConfig() {
        ReconBillNoConfigVO vo = reconConfigAppService.loadDefaultBillNoConfig();
        return Result.ok(vo);
    }

    @GetMapping("/billno-detail")
    @Operation(summary = "查询对账单号配置详情", operationId = "recon_config_billNo_detail")
    public Result<ReconConfigDetailVO> loadBillNoConfigDetail(@RequestParam("id") Long id) {
        ReconConfigDetailVO vo = reconConfigAppService.loadBillNoConfigDetail(id);
        return Result.ok(vo);
    }

    @PostMapping("/billno-list")
    @Operation(summary = "查询对账单号配置列表", operationId = "recon_config_billNo_list")
    public Result<ReconConfigDetailVO> listBillNoConfig(@Valid @RequestBody ReconListQueryRequest request) {
        ReconConfigDetailVO vo = reconConfigAppService.listBillNoConfig(
                request.getVendorCode(), request.getSheetNames());
        return Result.ok(vo);
    }

    @PostMapping("/billno-save")
    @Operation(summary = "保存对账单号配置", operationId = "recon_config_billNo_save")
    public Result<Long> saveBillNoConfig(@Valid @RequestBody ReconBillNoConfigSaveRequest request) {
        try {
            Long id = reconConfigAppService.saveBillNoConfig(request);
            return Result.ok(id);
        } catch (BusinessException e) {
            log.info("保存对账单号配置失败: {}", e.getMessage());
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/diff-threshold-default")
    @Operation(summary = "查询默认差异阈值配置", operationId = "recon_config_diff_threshold_default")
    public Result<ReconDiffThresholdVO> loadDefaultDiffThresholdConfig() {
        ReconDiffThresholdVO vo = reconConfigAppService.loadDefaultDiffThresholdConfig();
        return Result.ok(vo);
    }

    @GetMapping("/diff-threshold-detail")
    @Operation(summary = "查询差异阈值配置详情", operationId = "recon_config_diff_threshold_detail")
    public Result<ReconConfigDetailVO> loadDiffThresholdConfigDetail(@RequestParam("id") Long id) {
        ReconConfigDetailVO vo = reconConfigAppService.loadDiffThresholdConfigDetail(id);
        return Result.ok(vo);
    }

    @PostMapping("/diff-threshold-list")
    @Operation(summary = "查询差异阈值配置列表", operationId = "recon_config_diff_threshold_list")
    public Result<ReconConfigDetailVO> listDiffThresholdConfig(@Valid @RequestBody ReconListQueryRequest request) {
        ReconConfigDetailVO vo = reconConfigAppService.listDiffThresholdConfig(
                request.getVendorCode(), request.getSheetNames());
        return Result.ok(vo);
    }

    @PostMapping("/diff-threshold-save")
    @Operation(summary = "保存差异阈值配置", operationId = "recon_config_diff_threshold_save")
    public Result<Long> saveDiffThreshold(@Valid @RequestBody ReconDiffThresholdSaveRequest request) {
        try {
            Long id = reconConfigAppService.saveDiffThresholdConfig(request);
            return Result.ok(id);
        } catch (BusinessException e) {
            log.info("保存差异阈值配置失败: {}", e.getMessage());
            return Result.error(e.getMessage());
        }
    }

    // ========== ReconController 原有接口（路径保持 /recon/*） ==========

    @PostMapping("/page")
    @Operation(operationId = "recon_page", summary = "对账分页查询", description = "分页查询对账列表，支持账单/计提双视角")
    public Result<IPage<ReconResultBaseVO>> page(
            @Parameter(description = "查询条件", required = true)
            @Valid @RequestBody ReconQueryRequestDTO request) {
        IPage<ReconResultBaseVO> page = reconPageAppService.page(request);
        return Result.OK(page);
    }

    @GetMapping("/note/get")
    @Operation(operationId = "recon_note_get", summary = "获取备注", description = "按视角与ID查询备注 note 字段")
    public Result<StorageBillImportConfigDownloadVO.ReconNoteVO> getNote(
            @Parameter(description = "视角：bill|accrual", required = true) @RequestParam ReconPerspective perspective,
            @Parameter(description = "行ID", required = true) @RequestParam @NotNull Long id) {
        StorageBillImportConfigDownloadVO.ReconNoteVO vo = reconNoteService.getNote(perspective, id);
        if (vo == null) {
            return Result.error("对账记录不存在");
        }
        return Result.OK(vo);
    }

    @GetMapping("/diff-flag/get")
    @Operation(operationId = "recon_diff_flag_get", summary = "获取差异标记", description = "按视角与ID查询差异标记（落库：recon_diff_detail表，优先用户打标）")
    public Result<StorageBillImportConfigDownloadVO.ReconDiffFlagVO> getDiffFlag(
            @Parameter(description = "视角：bill|accrual", required = true) @RequestParam ReconPerspective perspective,
            @Parameter(description = "行ID", required = true) @RequestParam @NotNull Long id) {
        StorageBillImportConfigDownloadVO.ReconDiffFlagVO vo = reconDiffFlagService.getDiffFlag(perspective, id);
        if (vo == null) {
            return Result.error("对账记录不存在");
        }
        return Result.OK(vo);
    }


    @PutMapping("/note")
    @Operation(operationId = "recon_note_put", summary = "更新备注（部分更新）", description = "按视角与ID更新备注；允许空字符串覆盖")
    public Result<?> saveNote(
            @Parameter(description = "保存入参", required = true)
            @Valid @RequestBody ReconNoteSaveRequest request) {
        reconNoteService.saveNote(request);
        return Result.OK();
    }



    @PutMapping("/diff-flag")
    @Operation(operationId = "recon_diff_flag_put", summary = "更新差异标记（覆盖保存，可清空）", description = "按视角与ID更新差异标记（落库：recon_diff_detail表，tag_source=1表示用户打标）")
    public Result<?> saveDiffFlag(
            @Parameter(description = "保存入参", required = true)
            @Valid @RequestBody ReconDiffFlagSaveRequest request) {
        reconDiffFlagService.saveDiffFlag(request);
        return Result.OK();
    }

    @PostMapping("/export")
    @Operation(summary = "对账结果导出（账单/计提）", operationId = "recon_export")
    public Result<Object> export(@Valid @RequestBody ReconExportRequest request) {
        return Result.ok(reconPageAppService.submitExportTask(request));
    }

    @PostMapping("/export/diff")
    @Operation(summary = "对账差异结果导出（账单/计提）", operationId = "recon_diff_export")
    public Result<Object> exportDiff(@Valid @RequestBody ReconExportRequest request) {
        return Result.ok(reconPageAppService.submitDiffExportTask(request));
    }

}
