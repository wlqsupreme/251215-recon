package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.*;

@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EcangApiResponse {
    // 业务层判断标识
    private boolean success;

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
    
    // 原始响应内容
    private String raw;

    public static EcangApiResponse success(String bizContent) {
        return EcangApiResponse.builder()
                .code("200")
                .success(true)
                .bizContent(bizContent)
                .build();
    }
    
    public static EcangApiResponse failure(Integer code, String error) {
        return EcangApiResponse.builder()
                .code(String.valueOf(code))
                .success(false)
                .message(error)
                .build();
    }
    

}