package org.bsq.tms.fee.modules.accrual.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SelfDeliveryEnum {

    IS_PICKUP(1, true),
    IS_NOT_PICKUP(0, false);

    private int value;

    private boolean isSelfDelivery;

    public static boolean isPickup(int value) {
        for (SelfDeliveryEnum selfDeliveryEnum : SelfDeliveryEnum.values()) {
            if (selfDeliveryEnum.getValue() == value) {
                return selfDeliveryEnum.isSelfDelivery;
            }
        }
        return false;
    }

}
