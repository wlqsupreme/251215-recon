package org.bsq.tms.fee.modules.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryRequestDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconSnapshotQueryRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;

import java.util.List;

/**
* @author linyinghao
* @description 针对表【recon_bill_view(对账结果视图-账单视角)】的数据库操作Mapper
* @createDate 2025-12-17 11:25:27
* @Entity org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView
*/
public interface ReconBillViewMapper extends BaseMapper<ReconBillView> {

    /**
     * 分页查询（/recon/page 账单视角）
     */
        IPage<ReconResultBaseVO> selectBillPage(
                Page<ReconResultBaseVO> page,
            @Param("req") ReconQueryRequestDTO req,
            @Param("dateColumn") String dateColumn,
            @Param("feeColumn") String feeColumn,
            @Param("perspectiveStr") String perspectiveStr,
            @Param("bsqVendorCodes") List<String> bsqVendorCodes,
            @Param("ecmVendorCodes") List<String> ecmVendorCodes,
            @Param("warehouseCodes") List<String> warehouseCodes,
            @Param("platformOrderNoList") List<String> platformOrderNoList,
            @Param("keyBusinessCodeList") List<String> keyBusinessCodeList,
            @Param("trackingNoList") List<String> trackingNoList,
            @Param("referenceOrderNoList") List<String> referenceOrderNoList,
            @Param("overseasOrderNoList") List<String> overseasOrderNoList,
            @Param("isaNoList") List<String> isaNoList,
            @Param("arnNoList") List<String> arnNoList,
            @Param("invoiceNoList") List<String> invoiceNoList,
            @Param("effectiveFeeCodes") List<String> effectiveFeeCodes,
            @Param("effectiveBizCodes") List<String> effectiveBizCodes
    );

    /**
     * 分页查询总数（只查 count，不 join）
     */
    Long selectBillPageCount(
            @Param("req") ReconQueryRequestDTO req,
            @Param("dateColumn") String dateColumn,
            @Param("feeColumn") String feeColumn,
            @Param("perspectiveStr") String perspectiveStr,
            @Param("bsqVendorCodes") List<String> bsqVendorCodes,
            @Param("ecmVendorCodes") List<String> ecmVendorCodes,
            @Param("warehouseCodes") List<String> warehouseCodes,
            @Param("platformOrderNoList") List<String> platformOrderNoList,
            @Param("keyBusinessCodeList") List<String> keyBusinessCodeList,
            @Param("trackingNoList") List<String> trackingNoList,
            @Param("referenceOrderNoList") List<String> referenceOrderNoList,
            @Param("overseasOrderNoList") List<String> overseasOrderNoList,
            @Param("isaNoList") List<String> isaNoList,
            @Param("arnNoList") List<String> arnNoList,
            @Param("invoiceNoList") List<String> invoiceNoList,
            @Param("effectiveFeeCodes") List<String> effectiveFeeCodes,
            @Param("effectiveBizCodes") List<String> effectiveBizCodes
    );

    /**
     * 分页查询 id 列表（只查 id，不 join，不查大字段）
     */
    List<Long> selectBillPageIds(
            Page<Long> page,
            @Param("req") ReconQueryRequestDTO req,
            @Param("dateColumn") String dateColumn,
            @Param("feeColumn") String feeColumn,
            @Param("perspectiveStr") String perspectiveStr,
            @Param("bsqVendorCodes") List<String> bsqVendorCodes,
            @Param("ecmVendorCodes") List<String> ecmVendorCodes,
            @Param("warehouseCodes") List<String> warehouseCodes,
            @Param("platformOrderNoList") List<String> platformOrderNoList,
            @Param("keyBusinessCodeList") List<String> keyBusinessCodeList,
            @Param("trackingNoList") List<String> trackingNoList,
            @Param("referenceOrderNoList") List<String> referenceOrderNoList,
            @Param("overseasOrderNoList") List<String> overseasOrderNoList,
            @Param("isaNoList") List<String> isaNoList,
            @Param("arnNoList") List<String> arnNoList,
            @Param("invoiceNoList") List<String> invoiceNoList,
            @Param("effectiveFeeCodes") List<String> effectiveFeeCodes,
            @Param("effectiveBizCodes") List<String> effectiveBizCodes
    );

    /**
     * 按 ids 回表查询详情（包含必要 join）
     */
    List<ReconResultBaseVO> selectBillPageByIds(
            @Param("ids") List<Long> ids,
            @Param("dateColumn") String dateColumn,
            @Param("feeColumn") String feeColumn
    );

    /**
     * 游标方式查询导出列表，按id升序并限制条数
     */
    List<ReconResultBaseVO> listDetailForExport(@Param("req") ReconSnapshotQueryRequest request,
                                                @Param("dateColumn") String dateColumn,
                                                @Param("feeColumn") String feeColumn,
                                                @Param("perspectiveStr") String perspectiveStr,
                                                @Param("bsqVendorCodes") List<String> bsqVendorCodes,
                                                @Param("ecmVendorCodes") List<String> ecmVendorCodes,
                                                @Param("warehouseCodes") List<String> warehouseCodes,
                                                @Param("platformOrderNoList") List<String> platformOrderNoList,
                                                @Param("keyBusinessCodeList") List<String> keyBusinessCodeList,
                                                @Param("trackingNoList") List<String> trackingNoList,
                                                @Param("referenceOrderNoList") List<String> referenceOrderNoList,
                                                @Param("overseasOrderNoList") List<String> overseasOrderNoList,
                                                @Param("isaNoList") List<String> isaNoList,
                                                @Param("arnNoList") List<String> arnNoList,
                                                @Param("invoiceNoList") List<String> invoiceNoList,
                                                @Param("effectiveFeeCodes") List<String> effectiveFeeCodes,
                                                @Param("effectiveBizCodes") List<String> effectiveBizCodes);

    /**
     * 游标方式查询"仅差异"导出列表，按id升序并限制条数
     */
    List<ReconResultBaseVO> listDiffForExport(@Param("req") ReconSnapshotQueryRequest request,
                                                @Param("dateColumn") String dateColumn,
                                                @Param("feeColumn") String feeColumn,
                                                @Param("perspectiveStr") String perspectiveStr,
                                                @Param("bsqVendorCodes") List<String> bsqVendorCodes,
                                                @Param("ecmVendorCodes") List<String> ecmVendorCodes,
                                                @Param("warehouseCodes") List<String> warehouseCodes,
                                                @Param("platformOrderNoList") List<String> platformOrderNoList,
                                                @Param("keyBusinessCodeList") List<String> keyBusinessCodeList,
                                                @Param("trackingNoList") List<String> trackingNoList,
                                                @Param("referenceOrderNoList") List<String> referenceOrderNoList,
                                                @Param("overseasOrderNoList") List<String> overseasOrderNoList,
                                                @Param("isaNoList") List<String> isaNoList,
                                                @Param("arnNoList") List<String> arnNoList,
                                                @Param("invoiceNoList") List<String> invoiceNoList,
                                                @Param("effectiveFeeCodes") List<String> effectiveFeeCodes,
                                                @Param("effectiveBizCodes") List<String> effectiveBizCodes);


    /**
     * 服务商编码查询（按来源、模糊/精确、关键字）
     */
    List<String> selectVendorCodes(@Param("keyword") String keyword,
                                   @Param("exact") boolean exact,
                                   @Param("source") String source,
                                   @Param("limit") int limit);

    /**
     * 仓库名称模糊查询仓库编码
     */
    List<String> selectWarehouseCodes(@Param("keyword") String keyword,
                                      @Param("limit") int limit);
}




