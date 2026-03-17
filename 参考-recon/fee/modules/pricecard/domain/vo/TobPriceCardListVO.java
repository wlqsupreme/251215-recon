package org.bsq.tms.fee.modules.pricecard.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * TOB价卡列表VO
 */
@Data
@Schema(description = "TOB价卡列表VO")
public class TobPriceCardListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "价卡ID", example = "1")
    private Long id;

    @Schema(description = "价卡名称", example = "TE平台自提-品展UPS-E-EN-尾程模板")
    private String priceCardName;

    @Schema(description = "价卡类型", example = "tob")
    private String cardType;

    @Schema(description = "状态：0-启用中，1-不可用", example = "0")
    private Integer status;

    @Schema(description = "状态标签", example = "启用中")
    private String statusLabel;

    @Schema(description = "关联服务商名称（多个逗号分隔）", example = "倍思奇服务商名称")
    private String vendorNames;

    @Schema(description = "国家代码", example = "US")
    private String countryCode;

    @Schema(description = "国家名称", example = "美国")
    private String countryName;

    @Schema(description = "币种", example = "USD")
    private String currency;

    @Schema(description = "FC codes（多个逗号分隔）", example = "FC001,FC002")
    private String fcCode;

    @Schema(description = "更新时间", example = "2025-10-02 10:00:09")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updatedTime;

    @Schema(description = "更新人", example = "Yami Yan颜依依")
    private String updatedBy;

    @Schema(description = "创建时间", example = "2025-10-01 10:00:09")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdTime;

    @Schema(description = "创建人", example = "Yami Yan颜依依")
    private String createdBy;

    @Schema(description = "绑定关系详情（包含名称、编码等完整信息）")
    private List<PriceCardBindingVO> bindings;
}

