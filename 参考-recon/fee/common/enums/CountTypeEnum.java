package org.bsq.tms.fee.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CountTypeEnum {

    PCS_COUNT(1, "pcsCount"),
    PALLET_COUNT(2, "palletCount");

    private Integer code;

    private String desc;

}
