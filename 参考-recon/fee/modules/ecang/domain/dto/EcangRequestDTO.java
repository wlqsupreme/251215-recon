package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EcangRequestDTO extends EcangBaseRequestDTO {

    private Integer page;
    @JSONField(name="page_size")
    private Integer pageSize;
    private AllotOrderTrialRequestDTO condition;
}
