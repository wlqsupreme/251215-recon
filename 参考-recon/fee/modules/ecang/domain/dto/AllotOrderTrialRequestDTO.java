package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.util.List;

@Data
public class AllotOrderTrialRequestDTO {

    @JSONField(name = "user_account")
    private String userAccount;
    @JSONField(name = "start_time")
    private String startTime;
    @JSONField(name = "end_time")
    private String endTime;
    @JSONField(name = "order_code_list")
    private List<String> orderCodeList;

}
