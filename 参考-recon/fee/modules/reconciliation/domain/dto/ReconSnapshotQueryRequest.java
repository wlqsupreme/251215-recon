package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.util.Date;

/**
 * 计提快照分页查询请求
 */
@Data
@Schema(description = "对账结果分页查询条件")
public class ReconSnapshotQueryRequest extends ReconQueryRequestBaseDTO{

    @Min(value = 1, message = "页码必须大于0")
    @Schema(description = "页码，从1开始", example = "1")
    private Integer pageNo = 1;

    @Min(value = 1, message = "分页大小必须大于0")
    @Max(value = 200, message = "分页大小不能超过200")
    @Schema(description = "分页大小，最大200", example = "20")
    private Integer pageSize = 20;

    @JsonIgnore  // Jackson注解：Spring MVC @RequestBody 反序列化时忽略
    @JSONField(serialize = false, deserialize = false)  // FastJSON注解：任务参数序列化时忽略
    @Schema(description = "已处理字段（内部使用，不序列化）")
    private ReconQueryAssembleContext ctx;

    @Hidden
    private Long lastId;

    private Date startTime;

    private Date endTime;
}


