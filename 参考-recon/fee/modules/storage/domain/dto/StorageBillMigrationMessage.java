package org.bsq.tms.fee.modules.storage.domain.dto;

import lombok.Data;

@Data
public class StorageBillMigrationMessage {
    private Long recordId;
    private String importType;
    private String result;
}
