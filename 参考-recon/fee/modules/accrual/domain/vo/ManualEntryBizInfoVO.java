package org.bsq.tms.fee.modules.accrual.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
@Schema(description = "费用补录-业务信息查询结果")
public class ManualEntryBizInfoVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "系统业务单号")
    private String businessCode;

    @Schema(description = "业务类型")
    private List<String> bizTypeList;

    @Schema(description = "国家")
    private String countryCode;

    @Schema(description = "仓库")
    private String warehouseCode;


    /**
     * 转换后的仓库名称
     */
    private String warehouseName;

    @Schema(description = "销售渠道")
    private String channelCode;

    @Schema(description = "ISA")
    private String isa;

    @Schema(description = "店铺")
    private String shopCode;

    @Schema(description = "店铺")
    private String shopName;

    @Schema(description = "币种")
    private String currencyCode;

    @Schema(description = "海外仓单号")
    private String overseasOrderCode;

    @Schema(description = "平台订单号")
    private String platformOrderCode;

    @Schema(description = "海外仓SKU")
    private String overseasSku;

    @Schema(description = "Item")
    private String item;


    @Schema(description = "业务类型")
    private String businessType;

    @Schema(description = "单据类型")
    private String orderType;

    @Schema(description = "VC单据类型")
    private String vcType;

    /**
     * 是否易仓履约：是/否
     */
    private String isDeliveryByEc;
}

