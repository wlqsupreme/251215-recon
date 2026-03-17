package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.util.Date;
import java.util.List;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 计提快照分页查询请求
 */
@Data
@Schema(description = "计提快照分页查询条件")
public class AccrualSnapshotQueryRequest {

    @Min(value = 1, message = "页码必须大于0")
    @Schema(description = "页码，从1开始", example = "1")
    private Integer pageNo = 1;

    @Min(value = 1, message = "分页大小必须大于0")
    @Max(value = 200, message = "分页大小不能超过200")
    @Schema(description = "分页大小，最大200", example = "20")
    private Integer pageSize = 20;

    @Schema(description = "计费开始日期（包含）", example = "2025-10-01")
    private String startBillingDate;

    @Schema(description = "计费结束日期（包含）", example = "2025-10-31")
    private String endBillingDate;

    @Schema(description = "仓库编码集合", example = "[\"WH001\",\"WH002\"]")
    private List<String> warehouseCodes;

    @Schema(description = "销售渠道编码集合", example = "[\"AMAZON\",\"SHOPIFY\"]")
    private List<String> channels;

    /**
     * ======================= 业务类型（明细维度） =======================
     */

    @Schema(description = "一级业务类型列表（多选）", example = "[\"STORAGE\",\"INBOUND\",\"OUTBOUND\"]")
    private List<String> bizTypeLevel1List;

    @Schema(description = "二级业务类型列表（多选）", example = "[\"SALES_OUT\",\"TRANSFER_OUT\"]")
    private List<String> bizTypeLevel2List;

    @Schema(description = "三级业务类型列表（多选）", example = "[\"OUT_SD_VCDF\",\"OUT_SD_VCPO\"]")
    private List<String> bizTypeLevel3List;

    /**
     * ======================= 费用类型（明细维度） =======================
     */
    @Schema(description = "一级费用类型列表（多选）", example = "[\"仓租费\",\"操作费\"]")
    private List<String> feeTypeLevel1List;

    @Schema(description = "二级费用类型列表（多选）", example = "[\"基础仓租\",\"出库操作费\"]")
    private List<String> feeTypeLevel2List;

    @Schema(description = "费用小类列表（多选）", example = "[\"基础仓租\",\"库内增值服务费\"]")
    private List<String> feeTypeLevel3List;

    /**
     * ======================= 店铺相关字段 =======================
     */
    @Schema(description = "店铺编码列表（多选）", example = "[\"SHOP001\",\"SHOP002\"]")
    private List<String> shopCodes;

    /**
     * ======================= 明细筛选字段（来自 fee_accrual_detail） =======================
     */
    @Schema(description = "国家列表（多选）", example = "[\"US\",\"CA\"]")
    private List<String> countries;

    @Schema(description = "服务商列表（多选）", example = "[\"德威海外仓（美国）\"]")
    private List<String> serviceProviders;

    @Schema(description = "海外仓SKU（精确匹配）", example = "EMDS0923Hnn001")
    private String overseasSku;

    @Schema(description = "ITEM（精确匹配）", example = "EMDS0923Hnn001")
    private String itemCode;

    @Schema(description = "Model（精确匹配）", example = "MODEL001")
    private String model;

    @Schema(description = "业务单号（精确匹配）", example = "OUT20251117001")
    private String systemOutboundNo;

    private List<String> systemOutboundNoList;

    @Schema(description = "海外仓单号（精确匹配）", example = "OW20251117001")
    private String overseasOrderNo;

    private List<String> overseasOrderNoList;

    @Schema(description = "平台订单号（精确匹配）", example = "260267311-A")
    private String platformOrderNo;

    private List<String> platformOrderNoList;

    @Schema(description = "状态过滤列表", example = "[\"SUCCESS\",\"FAILED\"]")
    private List<String> statusList;

    @Schema(description = "排序字段，支持 created_time/billing_date/calc_time/total_amount", example = "created_time")
    private String column;

    @Schema(description = "异常类型", example = "CANCEL")
    private List<String> issueType;

    @Size(max = 4, message = "排序方向长度不正确")
    @Schema(description = "排序方向（asc/desc），不区分大小写", example = "desc")
    private String order;

    @Hidden
    private Long lastId;

    @Hidden
    private Date startTime;

    @Hidden
    private Date endTime;
}


