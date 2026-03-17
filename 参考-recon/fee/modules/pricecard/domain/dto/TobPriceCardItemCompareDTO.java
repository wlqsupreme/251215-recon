package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.util.List;

/**
 * ToB价卡费用项对比DTO（用于操作日志）
 */
@Data
@ChangeObject("ToB价卡")
public class TobPriceCardItemCompareDTO {

    /**
     * 价卡ID
     */
    @ChangeField(name = "价卡ID", primaryKey = true, order = 1)
    private Long id;

    /**
     * 价卡名称
     */
    @ChangeField(name = "价卡名称", compare = true, order = 2)
    private String priceCardName;

    /**
     * 价卡类型
     */
    private String cardType;

    /**
     * 国家二字码
     */
    @ChangeField(name = "国家", compare = true, order = 3)
    private String countryCode;

    /**
     * 关联服务商ID列表
     */
    @ChangeField(name = "关联服务商列表", compare = true, order = 3)
    private List<SupplierItemDTO> referenceIds;

    /**
     * 费用项明细列表
     */
    @ChangeField(name = "费用项明细列表", compare = true, renderAsTable = true, order = 4)
    private List<TobPriceCardFeeItemCompareDTO> items;

    @Data
    @ChangeObject("关联服务商列表")
    public static class SupplierItemDTO {
        @ChangeField(name = "关联服务商ID", primaryKey = true, order = 1)
        private Long id;
        @ChangeField(name = "关联服务商编码", compare = true, order = 2)
        private String code;
        @ChangeField(name = "关联服务商名称", compare = true, order = 3)
        private String name;
    }
}

