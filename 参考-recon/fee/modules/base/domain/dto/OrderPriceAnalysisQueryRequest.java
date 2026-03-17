package org.bsq.tms.fee.modules.base.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单价格分析查询请求参数
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@Schema(description = "订单价格分析查询请求")
public class OrderPriceAnalysisQueryRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 审核开始时间
     */
    @Schema(description = "审核开始时间", required = true, example = "2025-11-01 00:00:00")
    private String verifyStartDate;

    /**
     * 审核结束时间
     */
    @Schema(description = "审核结束时间", required = true, example = "2025-11-30 23:59:59")
    private String verifyEndDate;

    /**
     * 页码（从1开始）
     */
    @Schema(description = "页码（从1开始）", example = "1")
    private Integer pageNo = 1;

    /**
     * 每页条数
     */
    @Schema(description = "每页条数", example = "10")
    private Integer pageSize = 10;
}

