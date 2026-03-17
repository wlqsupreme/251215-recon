package org.bsq.tms.fee.modules.pricecard.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 价卡状态更新结果VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "价卡状态更新结果VO")
public class PriceCardStatusUpdateResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "成功数量", example = "3")
    private Integer successCount;

    @Schema(description = "失败数量", example = "0")
    private Integer failedCount;

    @Schema(description = "失败详情")
    private List<FailedDetail> failedDetails;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "失败详情")
    public static class FailedDetail implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "价卡ID", example = "1")
        private Long id;

        @Schema(description = "价卡名称", example = "测试价卡")
        private String priceCardName;

        @Schema(description = "失败原因", example = "价卡不存在")
        private String reason;
    }
}

