package org.bsq.tms.fee.modules.accrual.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TransportModeEnum {

    TRUNK("truck", "卡车"),
    EXPRESS("express", "快递");

    private String code;

    private String description;


}
