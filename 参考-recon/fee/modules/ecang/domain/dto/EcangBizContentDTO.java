package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.util.List;

@Data
public class EcangBizContentDTO {

    private List<AllotOrderTrialDTO> data;

    private String total;

    private Integer page;

    @JSONField(name = "page_size")
    private Integer pageSize;

}
