package org.bsq.tms.fee.modules.reconciliation.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Mapper 层承载对账差异标记字段（避免直接依赖 VO）
 */
@Data
public class ReconDiffFlagRow {
    private Long id;
    /**
     * 差异标签id（逗号拼接）
     */
    private String diffFlag;
    private Integer userTagged;
    private String updatedBy;
    private LocalDateTime updatedTime;
}


