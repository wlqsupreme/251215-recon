package org.bsq.tms.fee.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "ecang")
public class EcangProperties {
    // 服务ID
    private String serviceId;

    // 应用KEY
    private String appKey;

    // 应用密钥
    private String appSecret;

    private String apiToken;
}
