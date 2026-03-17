package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.util.List;

/**
 * 导出对比DTO（用于价卡导入操作日志）
 */
@Data
@ChangeObject
public class ExportCompareDTO {

    @ChangeField(name = "上传文件",htmlTag = "a-link", linkTextField = "fileName", order = 0)
    private String ossPath;
    
    @ChangeField(name = "文件名称",htmlTag = "a-text", order = 1)
    private String fileName;
    
    @ChangeField(name = "费用项明细", compare = true, renderAsTable = true, order = 2)
    private List<?> items;  // 使用通配符支持不同的费用项类型

}
