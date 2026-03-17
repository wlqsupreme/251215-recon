package org.bsq.tms.fee.modules.accrual.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 费用补录单分页查询请求
 */
@Data
@Schema(description = "费用补录单分页查询请求")
public class ManualEntryQueryRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNo = 1;

    @Schema(description = "每页大小", example = "20")
    private Integer pageSize = 20;

    @Schema(description = "排序字段", example = "entry_id")
    private String column = "entry_id";

    @Schema(description = "排序方式：asc-升序，desc-降序", example = "desc", allowableValues = {"asc", "desc"})
    private String order = "desc";

    @Schema(description = "计费开始日期（含）", example = "2025-01-01")
    private String billingDateStart;

    @Schema(description = "计费结束日期（含）", example = "2025-01-31")
    private String billingDateEnd;

    @Schema(description = "创建开始日期（含）", example = "2025-01-01 00:00:00")
    private String createdTimeStart;

    @Schema(description = "创建结束日期（含）", example = "2025-01-31 23:59:59")
    private String createdTimeEnd;

    @Schema(description = "仓库代码", example = "[\"SZ01\", \"GZ02\"]")
    private List<String> warehouseCodes;

    @Schema(description = "销售渠道编码", example = "[\"AMAZON\", \"EBAY\"]")
    private List<String> channels;

    @Schema(description = "业务类型编码", example = "[\"BIZ_L1\", \"BIZ_L1_A\"]")
    private List<String> bizTypeLevelList;

    @Schema(description = "费用类型编码", example = "[\"FEE_TYPE_A\", \"FEE_TYPE_B\"]")
    private List<String> feeTypeLevelList;

    @Schema(description = "出库单号", example = "[\"CK202501010001\", \"CK202501010002\"]")
    private List<String> outboundNos;

    @Schema(description = "海外仓单号", example = "[\"HW202501010001\", \"HW202501010002\"]")
    private List<String> overseasOrderNos;

    @Schema(description = "平台单号", example = "[\"PF202501010001\", \"PF202501010002\"]")
    private List<String> platformOrderNos;

    @Schema(description = "isa号", example = "[\"PF202501010001\", \"PF202501010002\"]")
    private List<String> isa;

    @Schema(description = "补录单号", example = "[\"BL202501010001\", \"BL202501010002\"]")
    private List<String> entryNos;

    @Schema(description = "海外仓SKU", example = "[\"SKU001\", \"SKU002\"]")
    private List<String> overseasSkus;

    @Schema(description = "Item编码", example = "[\"ITEM001\", \"ITEM002\"]")
    private List<String> itemCodes;

    @Schema(description = "Model", example = "[\"MDL001\", \"MDL002\"]")
    private List<String> models;

    @Schema(description = "店铺编码", example = "[\"STORE001\", \"STORE002\"]")
    private List<String> storeCodes;

    @Schema(description = "创建人", example = "[\"19969g7a\", \"e9d94977\"]")
    private List<String> createdBys;

    @Schema(description = "国家编码", example = "[\"US\", \"UK\"]")
    private List<String> countries;

    @Schema(description = "币种", example = "[\"USD\", \"EUR\"]")
    private List<String> currencies;

    @Schema(description = "是否已计提：Y-已计提 N-未计提", example = "Y", allowableValues = {"Y", "N"})
    private String accrualFlag;

}

