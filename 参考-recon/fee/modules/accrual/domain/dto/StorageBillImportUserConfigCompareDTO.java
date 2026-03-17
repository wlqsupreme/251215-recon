package org.bsq.tms.fee.modules.accrual.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @description: 仓租/账单导入用户配置对比DTO - 用于操作日志记录
 *  字段与 StorageBillImportUserConfigVO 保持一致
 * @author: Awei
 * @date: 2026/1/4
 */
@Data
@ChangeObject
public class StorageBillImportUserConfigCompareDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ChangeField(name = "配置ID", primaryKey = true, order = 0)
    private Long id;

    @ChangeField(name = "配置类型", compare = true, order = 1)
    private StorageBillImportEnums.Type configType;

    @ChangeField(name = "服务商编码", compare = true, order = 2)
    private String vendorCode;

    @ChangeField(name = "服务商名称", compare = true, order = 3)
    private String vendorName;

    @ChangeField(name = "Sheet名称", compare = true, order = 4)
    private String sheetName;

    @ChangeField(name = "配置项", compare = true, renderAsTable = true, order = 5)
    private List<StorageBillImportConfigItem> configItems;

    @Data
    @ChangeObject
    public static class StorageBillImportConfigItem {

        @NotBlank(message = "宽表字段不能为空")
        @ChangeField(name = "宽表字段", primaryKey = true, compare = true, order = 10)
        private String dbField;

        @ChangeField(name = "字段中文名", compare = true, order = 11)
        private String displayName;

        @ChangeField(name = "服务商表头", compare = true, order = 12)
        private String vendorHeaderList;

        @ChangeField(name = "映射方式", compare = true, order = 13)
        private String mappingMode;

        @ChangeField(name = "内容", compare = true, order = 14)
        private String content;

        @ChangeField(name = "字段值类型", compare = true, order = 15)
        private String valueType;

        @ChangeField(name = "是否必填", compare = true, order = 16)
        private String required;

        @ChangeField(name = "排序", compare = true, order = 17)
        private String sort;
    }
}

