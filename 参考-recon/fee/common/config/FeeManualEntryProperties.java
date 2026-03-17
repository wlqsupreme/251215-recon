package org.bsq.tms.fee.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 费用补录配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "accrual.manual-entry")
public class FeeManualEntryProperties {

    private ImportConfig importConfig = new ImportConfig();

    private ListConfig list = new ListConfig();

    private Integer transactionTimeoutSeconds = 30;

    @Data
    public static class ImportConfig {
        private boolean tolerant = true;
        private int batchSize = 200;
    }

    @Data
    public static class ListConfig {
        private int maxIdQuery = 200;
        private int maxSkuQuery = 20;
    }
}

