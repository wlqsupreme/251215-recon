package org.bsq.tms.fee.modules.base.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @Author：qh --- @Date：2025/11/13 10:10
 */
@Data
public class TransportModeVO {

    @Schema(description = "运输方式ID")
    private Long transportId;

    @Schema(description = "运输方式名称")
    private String transportName;

    @Schema(description = "归属大类")
    private String transportCategory;

    @Schema(description = "运输方式编码")
    private String transportCode;

    @Schema(description = "自提(1是/0否)")
    private Integer selfDelivery;

    @Schema(description = "状态（1启用中/0不可用）")
    private Integer status;

    @Schema(description = "是否打托 1-打托,0-非打托")
    private Integer isPallet;

}
