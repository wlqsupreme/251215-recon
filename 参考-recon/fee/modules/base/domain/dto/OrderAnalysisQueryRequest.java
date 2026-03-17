package org.bsq.tms.fee.modules.base.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 订单分析查询请求参数
 */
@Data
@Schema(description = "订单分析查询请求")
public class OrderAnalysisQueryRequest {

    @NotNull(message = "开始时间不能为空")
    @Schema(description = "核验开始时间", required = true, example = "2025-11-12 09:00:00")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime verifyStartDate;

    @NotNull(message = "结束时间不能为空")
    @Schema(description = "核验结束时间", required = true, example = "2025-11-12 16:00:00")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime verifyEndDate;
}

