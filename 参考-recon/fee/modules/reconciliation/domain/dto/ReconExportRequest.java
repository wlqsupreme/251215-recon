package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "对账结果导出请求")
public class ReconExportRequest extends ReconQueryRequestBaseDTO {

    @JsonIgnore  // Jackson注解：Spring MVC @RequestBody 反序列化时忽略
    @JSONField(serialize = false, deserialize = false)  // FastJSON注解：任务参数序列化时忽略
    @Schema(description = "已处理字段（内部使用，不序列化）", hidden = true)
    private ReconQueryAssembleContext ctx;

    @NotNull
    @Schema(description = "导出字段", example = "[\"providerShortName\",\"billingDate\"]")
    private List<String> exportColumnList;
}
