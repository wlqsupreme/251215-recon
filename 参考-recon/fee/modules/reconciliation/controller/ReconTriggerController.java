package org.bsq.tms.fee.modules.reconciliation.controller;

import cn.hutool.core.collection.CollUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconReconcileRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.service.ReconTriggerAppService;
import org.jeecg.common.api.vo.Result;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 对账触发入口（账单/计提）
 */
@Slf4j
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/recon/trigger")
@Tag(name = "对账触发", description = "账单/计提触发入口，使用MQ实体构建对账任务")
public class ReconTriggerController {

    private final ReconTriggerAppService reconTriggerAppService;

    @PostMapping
    @Operation(summary = "触发对账", operationId = "recon_trigger", 
               description = "统一的对账触发接口，支持账单和计提两种类型")
    public Result<Boolean> trigger(@Valid @RequestBody ReconTaskMessage request) {
        // 根据消息内容判断是账单对账还是计提对账
        if (CollUtil.isNotEmpty(request.getBillIds()) || CollUtil.isNotEmpty(request.getInvoiceNos())) {
            reconTriggerAppService.triggerBillReconciliation(request);
        } else if (CollUtil.isNotEmpty(request.getSnapshotIds())) {
            reconTriggerAppService.triggerAccrualReconciliation(request);
        } else {
            log.warn("触发对账失败: snapshotIds和billIds都为空");
        }
        return Result.ok(true);
    }

    @PostMapping("/reconcile")
    @Operation(summary = "重新对账", operationId = "recon_reconcile",
               description = "根据服务商、发票号、sheet名称重新对账，将符合条件的账单记录的对账标识改为待对账，并分批发送MQ")
    public Result<Boolean> reconcile(@Valid @RequestBody ReconReconcileRequest request) {
        reconTriggerAppService.reconcileByCondition(request);
        return Result.ok(true);
    }
}


