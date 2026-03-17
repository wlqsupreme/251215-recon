package org.bsq.tms.fee.modules.storage.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportConfigDetailListParam;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportConfigExportParam;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigSaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageVendorConvertRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageVendorConvertResult;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportConfigDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportUserConfigVO;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportConfigAppService;
import org.jeecg.common.api.vo.Result;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 仓租/账单导入配置接口
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/storage/storage-config")
@Tag(name = "仓租账单导入配置管理", description = "仓租/账单导入配置相关接口")
@Validated
public class StorageBillImportConfigController {

    private final StorageBillImportConfigAppService storageBillImportConfigAppService;

    @GetMapping("/default")
    @Operation(summary = "默认映射配置", operationId = "storageImport_defaultConfig")
    public Result<StorageBillImportUserConfigVO> defaultConfig(@RequestParam("configType") StorageBillImportEnums.Type configType) {
        return Result.ok(storageBillImportConfigAppService.loadDefaultConfigDetail(configType));
    }

    @GetMapping("/detail")
    @Operation(summary = "配置详情", operationId = "storageImport_userConfig")
    public Result<StorageBillImportConfigDetailVO> userConfigDetail(@RequestParam(value = "id") Long id) {
        return Result.ok(storageBillImportConfigAppService.loadUserConfigDetail(id));
    }

    @PostMapping("/detail-list")
    @Operation(summary = "配置详情列表", operationId = "storageImport_userConfigList")
    public Result<StorageBillImportConfigDetailVO> userConfigList(@Valid @RequestBody StorageBillImportConfigDetailListParam param) {
        return Result.ok(storageBillImportConfigAppService.loadUserConfigDetailList(
                param.getConfigType(), param.getVendorCodes(), param.getSheetNames()));
    }

    @PostMapping("/save")
    @Operation(summary = "保存用户配置", operationId = "storageImport_saveConfig")
    public Result<Long> saveUserConfig(@Valid @RequestBody StorageBillImportUserConfigSaveRequest request) {
        Long id = null;
        try {
            id = storageBillImportConfigAppService.saveUserConfig(request);
        } catch (Exception e) {
            log.info(e.getMessage(), e);
            return Result.error(e.getMessage());
        }
        return Result.ok(id);
    }

    @GetMapping("/sheet-names")
    @Operation(summary = "查询所有sheet名称", operationId = "storageImport_listSheetNames")
    public Result<List<String>> listSheetNames(@RequestParam("configType") StorageBillImportEnums.Type configType) {
        return Result.ok(storageBillImportConfigAppService.listAllSheetNames(configType));
    }

    /**
     * 服务商数据转换（易仓 -> 倍思奇）
     */
    @PostMapping("/vendor-convert")
    @Operation(
            operationId = "storageImport_vendor_convert",
            summary = "服务商数据转换（易仓 -> 倍思奇）",
            description = "可重复调用，将导入记录与用户配置中的服务商编码/名称转换为倍思奇"
    )
    public Result<StorageVendorConvertResult> convertVendor(
            @Parameter(description = "转换参数（可选过滤导入类型、服务商编码；支持dryRun）")
            @Valid @RequestBody StorageVendorConvertRequest request) {
        return Result.ok(storageBillImportConfigAppService.convertVendor(request));
    }

    /**
     * 导出仓租/账单导入配置
     * <p>
     * 异步任务模式，导出配置数据，包括：
     * 1. 第一行是默认表头（displayName）
     * 2. 其他行是数据（vendorHeaderList，多个逗号分割）
     * 3. 文件命名包含时间、类型
     * 4. 生成Excel文件并上传到OSS
     *
     * @param param 导出参数（配置类型、服务商编码列表、Sheet名称列表）
     * @return 任务ID
     */
    @PostMapping("/export")
    @Operation(
            operationId = "storageImport_config_export",
            summary = "导出仓租/账单配置",
            description = "导出配置数据，第一行是默认表头，其他行是数据（vendorHeaderList，多个逗号分割），生成异步任务"
    )
    public Result<Long> exportConfig(
            @Parameter(description = "导出参数", required = true)
            @Valid @RequestBody StorageBillImportConfigExportParam param) {
        log.info("接收到仓租/账单配置导出请求, configType: {}, vendorCodes: {}, sheetNames: {}",
                param.getConfigType(), param.getVendorCodes(), param.getSheetNames());
        return Result.ok(storageBillImportConfigAppService.export(param));
    }
}

