package org.bsq.tms.fee.modules.accrual.core.engine;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class MergeField {

    private Integer totalQuantity;

    private Integer totalBoxCount;

    private BigDecimal totalWeight;

    private String palletType;

    private Integer totalPalletCount;

    private Integer totalSkuCount;

    private Integer totalPalletLabel;

    private Integer totalOversizedPalletLabel;

    private Integer productLabelCount;

    private Integer outerLabelCount;

    private Integer palletLabelCount;

    private Integer allPalletCount;

    private Integer allLabelCount;

}
