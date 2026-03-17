package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum YesNoEnum {

    /**
     * 0
     */
    NO(0, "否"),
    /**
     * 1
     */
    YES(1, "是");

    /**
     * 代码
     */
    private Integer code;
    /**
     * 描述
     */
    private String desc;

}