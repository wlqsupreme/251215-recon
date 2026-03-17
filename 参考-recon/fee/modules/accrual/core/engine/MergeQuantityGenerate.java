package org.bsq.tms.fee.modules.accrual.core.engine;

import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public class MergeQuantityGenerate {

    public final static MergeField generate(List<StandardizedRecord> records) {
        MergeField mergeField = new MergeField();
        int totalQuantity = records.stream().filter(r -> Objects.nonNull(r.getQuantity())).mapToInt(StandardizedRecord::getQuantity).sum();
        int totalBoxCount = records.stream().filter(r -> Objects.nonNull(r.getBoxCount())).mapToInt(StandardizedRecord::getBoxCount).sum();
        int standardPalletCount = records.stream().filter(r -> Objects.nonNull(r.getPalletQuantity())).mapToInt(StandardizedRecord::getPalletQuantity).sum();
        int extraPalletCount = records.stream().filter(r -> Objects.nonNull(r.getExtraPalletQuantity())).mapToInt(StandardizedRecord::getExtraPalletQuantity).sum();
        int productLabelCount = records.stream().filter(r -> Objects.nonNull(r.getProductLabel())).mapToInt(a -> Integer.parseInt(a.getProductLabel())).sum();
        int outerLabelCount = records.stream().filter(r -> Objects.nonNull(r.getOuterLabel())).mapToInt(a -> Integer.parseInt(a.getOuterLabel())).sum();
        int palletLabelCount = records.stream().filter(r -> Objects.nonNull(r.getPalletLabel())).mapToInt(StandardizedRecord::getPalletLabel).sum();
        mergeField.setProductLabelCount(productLabelCount);
        mergeField.setOuterLabelCount(outerLabelCount);
        mergeField.setPalletLabelCount(palletLabelCount);
        mergeField.setTotalQuantity(totalQuantity);
        mergeField.setTotalBoxCount(totalBoxCount);
        mergeField.setTotalPalletLabel(standardPalletCount);
        mergeField.setTotalOversizedPalletLabel(extraPalletCount);
        mergeField.setAllLabelCount(productLabelCount + outerLabelCount + palletLabelCount);
        mergeField.setAllPalletCount(standardPalletCount + extraPalletCount);
        if (standardPalletCount > 0) {
            mergeField.setPalletType("standard_pallet");
            mergeField.setTotalPalletCount(standardPalletCount + extraPalletCount);
        } else {
            if (extraPalletCount > 0) {
                mergeField.setPalletType("oversized_pallet");
                mergeField.setTotalPalletCount(extraPalletCount + standardPalletCount);
            }
        }
        Long skuCount = records.stream().map(StandardizedRecord::getOverseasSku).distinct().count();
        mergeField.setTotalSkuCount(skuCount.intValue());
        AtomicReference<BigDecimal> totalWeightKg = new AtomicReference<>(new BigDecimal(0));
        records.forEach(r -> {
            if (Objects.nonNull(r.getWeightKg())) {
                totalWeightKg.set(totalWeightKg.get().add(r.getWeightKg().multiply(new BigDecimal(r.getQuantity()))));
            }
        });
        mergeField.setTotalWeight(totalWeightKg.get());
        return mergeField;
    }

}
