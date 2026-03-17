package org.bsq.tms.fee.modules.reconciliation.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.service.ICommonTaskInfoService;
import org.bsq.tms.common.task.vo.TaskCreateVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryAssembleContext;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconExportRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryRequestDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;
import org.bsq.tms.fee.modules.reconciliation.service.ReconPageAppService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconPageDomainService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconQueryAssembler;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDetailEnrichmentService;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReconPageAppServiceImpl implements ReconPageAppService {

    private final ReconPageDomainService reconPageDomainService;
    private final ICommonTaskInfoService commonTaskInfoService;
    private final ReconQueryAssembler reconQueryAssembler;
    private final ReconDetailEnrichmentService enrichmentService;

    @Override
    public IPage<ReconResultBaseVO> page(ReconQueryRequestDTO request) {
        ReconQueryAssembleContext ctx = reconQueryAssembler.assemble(request);
        if (ctx.isVendorKeywordUnmatched()) {
            return Page.of(request.getPageNo(), request.getPageSize());
        }
        // 仓库编码为空列表时直接返回空
        if (ctx.getWarehouseCodes() != null && ctx.getWarehouseCodes().isEmpty()) {
            return Page.of(request.getPageNo(), request.getPageSize());
        }

        log.info("对账分页查询 op=page perspective={} pageNo={} pageSize={}",
                request.getPerspective(), request.getPageNo(), request.getPageSize());

        IPage<ReconResultBaseVO> page = reconPageDomainService.page(request, ctx);
        // 填充差异标签（从 recon_diff_detail 表获取，优先用户打标，包括CLEARED处理）
        enrichmentService.enrichAccrualDetails(page.getRecords(), request.getPerspective().name());
        return page;
    }
    @Override
    public Object submitExportTask(ReconExportRequest request) {
        ReconQueryAssembleContext ctx = reconQueryAssembler.assemble(request);
        if (ctx.isVendorKeywordUnmatched()) {
            return "供应商关键词已填但未命中任何编码";
        }
        // 仓库编码为空列表时直接返回空
        if (ctx.getWarehouseCodes() != null && ctx.getWarehouseCodes().isEmpty()) {
            return "仓库编码为空，对账结果导出失败";
        }
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_RECON_EXPORT.build());
        if (ReconPerspective.ACCRUAL.equals(request.getPerspective())) {
            taskCreateVO.setOriginName("对账结果（计提）导出.xlsx");
        } else {
            taskCreateVO.setOriginName("对账结果（对账）导出.xlsx");
        }
        // 注意：ctx 不在 request 中序列化（会导致序列化错误），而是在 Handler 中重新组装
        taskCreateVO.setParamJson(JSON.toJSONString(request));
        return commonTaskInfoService.createTask(taskCreateVO);
    }

    @Override
    public Object submitDiffExportTask(ReconExportRequest request) {
        ReconQueryAssembleContext ctx = reconQueryAssembler.assemble(request);
        if (ctx.isVendorKeywordUnmatched()) {
            return "供应商关键词已填但未命中任何编码";
        }
        // 仓库编码为空列表时直接返回空
        if (ctx.getWarehouseCodes() != null && ctx.getWarehouseCodes().isEmpty()) {
            return "仓库编码为空，对账差异结果导出失败";
        }
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_RECON_DIFF_EXPORT.build());
        if (ReconPerspective.ACCRUAL.equals(request.getPerspective())) {
            taskCreateVO.setOriginName("对账差异结果（计提）导出.xlsx");
        } else {
            taskCreateVO.setOriginName("对账差异结果（对账）导出.xlsx");
        }
        // 注意：ctx 不在 request 中序列化（会导致序列化错误），而是在 Handler 中重新组装
        taskCreateVO.setParamJson(JSON.toJSONString(request));
        return commonTaskInfoService.createTask(taskCreateVO);
    }

}


