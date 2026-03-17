package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serializable;
import java.util.List;

/**
 * 费用映射导出对比DTO（用于操作日志，包含多条数据）
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@ChangeObject
public class FeeMappingExportCompareDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * OSS路径
     */
    @ChangeField(name = "上传文件", htmlTag = "a-link", linkTextField = "fileName", order = 0)
    private String ossPath;

    /**
     * 文件名
     */
    @ChangeField(name = "文件名称", htmlTag = "a-text", order = 1)
    private String fileName;

    /**
     * 费用映射数据列表
     */
    @ChangeField(name = "费用映射明细", compare = true, renderAsTable = true, order = 2)
    private List<FeeMappingImportCompareDTO> items;
}

