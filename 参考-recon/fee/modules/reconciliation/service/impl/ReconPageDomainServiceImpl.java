package org.bsq.tms.fee.modules.reconciliation.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryAssembleContext;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryRequestDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconPageDomainService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class ReconPageDomainServiceImpl implements ReconPageDomainService {

    private final ReconBillViewMapper reconBillViewMapper;
    private final ReconAccrualViewMapper reconAccrualViewMapper;

    public ReconPageDomainServiceImpl(ReconBillViewMapper reconBillViewMapper,
                                      ReconAccrualViewMapper reconAccrualViewMapper) {
        this.reconBillViewMapper = reconBillViewMapper;
        this.reconAccrualViewMapper = reconAccrualViewMapper;
    }

    @Override
    public IPage<ReconResultBaseVO> page(ReconQueryRequestDTO request, ReconQueryAssembleContext ctx) {
        Page<ReconResultBaseVO> page = Page.of(request.getPageNo(), request.getPageSize());
        ReconPerspective perspective = request.getPerspective();
        String perspectiveStr = perspective.name(); // 转换为大写字符串：BILL 或 ACCRUAL
        if (perspective == ReconPerspective.BILL) {
            // 优化方案：三步查询
            // 1. 先查总数
            Long total = reconBillViewMapper.selectBillPageCount(
                request, ctx.getDateColumn(), ctx.getFeeColumn(), perspectiveStr,
                ctx.getBsqVendorCodes(), ctx.getEcmVendorCodes(), ctx.getWarehouseCodes(),
                ctx.getPlatformOrderNoList(), ctx.getKeyBusinessCodeList(), ctx.getTrackingNoList(),
                ctx.getReferenceOrderNoList(), ctx.getOverseasOrderNoList(), ctx.getIsaNoList(),
                ctx.getArnNoList(), ctx.getInvoiceNoList(),
                ctx.getEffectiveFeeCodes(), ctx.getEffectiveBizCodes()
            );
            
            // 2. 如果总数为0，直接返回空结果
            if (total == null || total == 0) {
                page.setTotal(0);
                page.setRecords(new ArrayList<>());
                return page;
            }
            
            // 3. 查 id 列表（只查 id，不 join）
            Page<Long> idPage = Page.of(request.getPageNo(), request.getPageSize());
            List<Long> ids = reconBillViewMapper.selectBillPageIds(
                idPage, request, ctx.getDateColumn(), ctx.getFeeColumn(), perspectiveStr,
                ctx.getBsqVendorCodes(), ctx.getEcmVendorCodes(), ctx.getWarehouseCodes(),
                ctx.getPlatformOrderNoList(), ctx.getKeyBusinessCodeList(), ctx.getTrackingNoList(),
                ctx.getReferenceOrderNoList(), ctx.getOverseasOrderNoList(), ctx.getIsaNoList(),
                ctx.getArnNoList(), ctx.getInvoiceNoList(),
                ctx.getEffectiveFeeCodes(), ctx.getEffectiveBizCodes()
            );
            
            // 4. 如果 ids 为空，直接返回空结果
            if (ids == null || ids.isEmpty()) {
                page.setTotal(total);
                page.setRecords(new ArrayList<>());
                return page;
            }
            
            // 5. 按 ids 回表查询详情（包含必要 join）
            List<ReconResultBaseVO> records = reconBillViewMapper.selectBillPageByIds(
                ids, ctx.getDateColumn(), ctx.getFeeColumn()
            );
            
            // 6. 设置分页信息
            page.setTotal(total);
            page.setRecords(records);
            return page;
        }
        // ACCRUAL 视角：优化方案：三步查询
        // 1. 先查总数
        Long total = reconAccrualViewMapper.selectAccrualPageCount(
            request, ctx.getDateColumn(), ctx.getFeeColumn(), perspectiveStr,
            ctx.getBsqVendorCodes(), ctx.getEcmVendorCodes(), ctx.getWarehouseCodes(),
            ctx.getPlatformOrderNoList(), ctx.getKeyBusinessCodeList(), ctx.getTrackingNoList(),
            ctx.getReferenceOrderNoList(), ctx.getOverseasOrderNoList(), ctx.getIsaNoList(),
            ctx.getArnNoList(), ctx.getInvoiceNoList(),
            ctx.getEffectiveFeeCodes(), ctx.getEffectiveBizCodes()
        );
        
        // 2. 如果总数为0，直接返回空结果
        if (total == null || total == 0) {
            page.setTotal(0);
            page.setRecords(new ArrayList<>());
            return page;
        }
        
        // 3. 查 id 列表（只查 id，不 join）
        Page<Long> idPage = Page.of(request.getPageNo(), request.getPageSize());
        List<Long> ids = reconAccrualViewMapper.selectAccrualPageIds(
            idPage, request, ctx.getDateColumn(), ctx.getFeeColumn(), perspectiveStr,
            ctx.getBsqVendorCodes(), ctx.getEcmVendorCodes(), ctx.getWarehouseCodes(),
            ctx.getPlatformOrderNoList(), ctx.getKeyBusinessCodeList(), ctx.getTrackingNoList(),
            ctx.getReferenceOrderNoList(), ctx.getOverseasOrderNoList(), ctx.getIsaNoList(),
            ctx.getArnNoList(), ctx.getInvoiceNoList(),
            ctx.getEffectiveFeeCodes(), ctx.getEffectiveBizCodes()
        );
        
        // 4. 如果 ids 为空，直接返回空结果
        if (ids == null || ids.isEmpty()) {
            page.setTotal(total);
            page.setRecords(new ArrayList<>());
            return page;
        }
        
        // 5. 按 ids 回表查询详情（包含必要 join）
        List<ReconResultBaseVO> records = reconAccrualViewMapper.selectAccrualPageByIds(
            ids, ctx.getDateColumn(), ctx.getFeeColumn()
        );
        
        // 6. 设置分页信息
        page.setTotal(total);
        page.setRecords(records);
        return page;
    }
}


