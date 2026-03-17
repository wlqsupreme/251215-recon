package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.util.List;

@Data
public class EcangResponseDTO {

    private String code;

    private String message;

    private Long timestamp;

    private String version;

    @JSONField(name = "nonce_str")
    private String nonceStr;

    @JSONField(name = "sign_type")
    private String signType;

    private String sign;

    @JSONField(name = "biz_content")
    private String bizContent;

    private List<EcangResponseErrorDTO> error;

    @Data
    public static class  EcangResponseErrorDTO {
        @JSONField(name = "error_code")
        private String errorCode;
        @JSONField(name = "error_msg")
        private String errorMsg;

    }

}
