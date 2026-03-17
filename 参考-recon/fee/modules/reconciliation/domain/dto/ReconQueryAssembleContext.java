package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.Builder;
import lombok.Value;

import java.util.List;

/**
 * 分页/导出查询预处理结果：包含安全的排序列、拆分后的列表等
 */
@Value
@Builder
public class ReconQueryAssembleContext {
    String dateColumn;
    String feeColumn;

    List<String> bsqVendorCodes;
    List<String> ecmVendorCodes;
    List<String> warehouseCodes;

    List<String> platformOrderNoList;
    List<String> keyBusinessCodeList;
    List<String> trackingNoList;
    List<String> referenceOrderNoList;
    List<String> overseasOrderNoList;
    List<String> isaNoList;
    List<String> arnNoList;
    List<String> invoiceNoList;

    /**
     * 供应商关键词已填但未命中任何编码，用于上层快速返回空结果
     */
    boolean vendorKeywordUnmatched;

    /**
     * 归一化后的费用类型编码列表（用于查询条件）
     * 前端传入 category_code，进行多层级归一化，去掉被子级覆盖的父级，返回 category_code 列表
     */
    List<String> effectiveFeeCodes;

    /**
     * 归一化后的业务类型 code 列表（用于查询条件）
     * 去掉被子级覆盖的父级，只保留有效的过滤条件
     */
    List<String> effectiveBizCodes;
}

