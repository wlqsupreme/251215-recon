package org.bsq.tms.fee.modules.reconciliation.domain.dto;

/**
 * 费用/业务分类节点（原始表记录）
 */
public record CategoryNode(
        Long id,
        Long parentId,
        Integer level,
        String code,
        String name,
        String path
) {
}


