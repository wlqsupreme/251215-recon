package org.bsq.tms.fee.modules.pricecard.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 价卡详情VO
 * 结构与编辑请求 WarehousePriceCardItemBatchEditParam 保持高度一致，便于前端复用
 */
@Data
@Schema(description = "价卡详情VO")
public class PriceCardDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    // ========== 与编辑请求一致的字段 ==========
    
    @Schema(description = "价卡ID", example = "1")
    private Long priceCardId;

    @Schema(description = "价卡名称", example = "美国仓库价卡")
    private String priceCardName;

    @Schema(description = "价卡类型：warehouse-仓库价卡，tob-TOB价卡", example = "warehouse")
    private String cardType;

    @Schema(description = "国家二字码", example = "US")
    private String countryCode;

    @Schema(description = "币种", example = "USD")
    private String currency;

    @Schema(description = "费用项明细列表（Warehouse: PriceCardItemDetailVO, TOB: PriceCardItemVO）")
    private List<?> items;

    // ========== 额外的展示和审计信息 ==========
    
    @Schema(description = "状态：-1-已废弃，0-不可用，1-启用中", example = "1")
    private Integer status;

    @Schema(description = "创建时间", example = "2025-10-02 10:00:09")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdTime;

    @Schema(description = "创建人", example = "Yami Yan颜依依")
    private String createdBy;

    @Schema(description = "更新时间", example = "2025-10-02 10:00:09")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updatedTime;

    @Schema(description = "更新人", example = "Yami Yan颜依依")
    private String updatedBy;

    // ========== 完整的绑定信息（比 referenceIds 更详细）==========
    
    @Schema(description = "绑定关系详情（包含名称、编码等完整信息）")
    private List<PriceCardBindingVO> bindings;
}

