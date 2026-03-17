package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Mapper 层承载对账备注字段（避免直接依赖 VO）
 */
@Data
public class ReconNoteRow {
    private Long id;
    private String note;
    private String updatedBy;
    private LocalDateTime updatedTime;
}


