package org.bsq.tms.fee.common.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author rambo.yang
 */
@Data
@ConfigurationProperties(prefix = "xxljob")
public class XxlJobProperties {

    private String adminAddress;

    private Executor executor;

    @Data
    public static class Executor {

        @Value("${spring.application.name}")
        private String appName;

        private String ip;

        private Integer port;

        private String logPath;

        private Integer logRetentionDays;
    }
}
