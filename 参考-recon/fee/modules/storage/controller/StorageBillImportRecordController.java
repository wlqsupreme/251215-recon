package org.bsq.tms.fee.modules.storage.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.bsq.tms.fee.job.StorageBillArchiveJob;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportDeleteRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportListQueryRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUploadRequest;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportRecord;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportRecordVO;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportRecordAppService;
import org.bsq.tms.fee.modules.storage.service.StorageBillImportRecordService;
import org.bsq.tms.fee.modules.storage.processor.StorageImportProcessor;
import org.jeecg.common.api.vo.Result;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 仓租/账单导入记录接口
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/storage/storage-import")
@Tag(name = "仓租账单导入记录管理", description = "仓租/账单导入记录、任务相关接口")
@Validated
public class StorageBillImportRecordController {

    private final StorageBillImportRecordAppService storageBillImportRecordAppService;
    private final StorageImportProcessor storageImportProcessor;
    private final StorageBillImportRecordService storageBillImportRecordService;
    private final StorageBillArchiveJob storageBillArchiveJob;

    @PostMapping("/list")
    @Operation(summary = "导入记录分页查询", operationId = "storageImport_list")
    public Result<IPage<StorageBillImportRecordVO>> page(@Valid @RequestBody StorageBillImportListQueryRequest request) {
        return Result.ok(storageBillImportRecordAppService.pageRecords(request));
    }

    @PostMapping("/upload")
    @Operation(summary = "提交导入任务", operationId = "storageImport_upload")
    public Result<Long> upload(@Valid @RequestBody StorageBillImportUploadRequest request) {
        return Result.ok(storageBillImportRecordAppService.submitImportTask(request));
    }

    @PostMapping("/delete")
    @Operation(summary = "批量删除导入记录", operationId = "storageImport_delete")
    public Result<Void> delete(@Valid @RequestBody StorageBillImportDeleteRequest request) {
        storageBillImportRecordAppService.deleteRecords(request);
        return Result.ok();
    }

    @GetMapping("/detail")
    @Operation(summary = "导入记录详情", operationId = "storageImport_detail")
    public Result<StorageBillImportRecordVO> detail(@RequestParam("recordId") Long recordId) {
        return Result.ok(storageBillImportRecordAppService.queryDetail(recordId));
    }

    @GetMapping("/test_run_process")
    @Operation(summary = "测试执行任务", operationId = "storageImport_test_run_process")
    public Result<Void> test_run_process(@RequestParam("recordId") Long recordId) {
        StorageBillImportRecord record = storageBillImportRecordService.getBaseMapper().selectById(recordId);
        storageImportProcessor.process(record);
        return Result.ok();
    }

    @GetMapping("/test_run_archive")
    @Operation(summary = "测试归档", operationId = "storageImport_test_run_archive")
    public Result<Void> test_run_archive() {

        storageBillArchiveJob.execute(null);
        return Result.ok();
    }
}

