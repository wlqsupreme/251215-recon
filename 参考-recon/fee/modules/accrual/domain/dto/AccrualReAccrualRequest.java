package org.bsq.tms.fee.modules.accrual.domain.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 重新计提请求
 */
@Data
@Schema(description = "重新计提请求")
public class AccrualReAccrualRequest {

    @Size(max = 500, message = "单次重新计提数量不能超过500条")
    @Schema(description = "重新计提的单号列表", example = "[aaa,bbb]")
    private List<String> orderNoS;

    // 计提时间
    @Schema(description = "计提时间", example = "2023-01-01")
    private String billingDate;

}


