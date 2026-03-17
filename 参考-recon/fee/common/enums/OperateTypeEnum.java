package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * @Author：qh --- @Date：2025/11/11 14:41
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
public enum OperateTypeEnum {

    CREATE("创建"), UPDATE("编辑"), DELETE("删除"), ENABLE("启用"), DISABLE("禁用"), STATUS_UPDATE("状态更新"), IMPORT("导入");

    private String operateType;
}
