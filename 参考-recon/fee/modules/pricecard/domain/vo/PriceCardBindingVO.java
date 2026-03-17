package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 价卡绑定关系VO
 */
@Data
@Schema(description = "价卡绑定关系VO")
public class PriceCardBindingVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "绑定对象ID（仓库ID或服务商ID）", example = "1")
    private Long referenceId;

    @Schema(description = "绑定对象名称", example = "ZHONGZHUANCANG【中转仓】")
    private String referenceName;

    @Schema(description = "绑定对象编码", example = "XXXXXXXX")
    private String referenceCode;
}

