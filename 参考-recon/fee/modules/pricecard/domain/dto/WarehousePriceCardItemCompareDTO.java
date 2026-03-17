package org.bsq.tms.fee.modules.pricecard.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.util.List;

@Data
@ChangeObject("仓库价卡")
public class WarehousePriceCardItemCompareDTO {
    /**
     * 价卡ID
     */
    @ChangeField(name = "价卡ID", primaryKey = true, order = 1)
    private Long id;

    /**
     * 价卡名称
     */
    @ChangeField(name = "模版名称", compare = true, order = 2)
    private String priceCardName;

    /**
     * 价卡类型：仓库价卡/TOB价卡
     */
    private String cardType;

    /**
     * 国家二字码
     */
    @ChangeField(name = "国家", compare = true, order = 3)
    private String countryCode;

    /**
     * 币种
     */
    @ChangeField(name = "币种", compare = true, order = 3)
    private String currency;

    /**
     * 关联仓库/服务商ID列表
     */
    @Schema(description = "关联仓库/服务商ID列表", example = "[1, 2, 3]")
    @ChangeField(name = "关联仓库/服务商ID列表", compare = true, order = 4)
    private List<WarehouseItemDTO> referenceIds;

    /**
     * 费用项明细列表
     */
    @ChangeField(name = "费用项明细列表", compare = true, htmlTag = "div",renderAsTable = true, order = 5)
    private List<WarehousePriceCardFeeItemCompareDTO> items;

    @Data
    @ChangeObject
    public static class WarehouseItemDTO {
        @ChangeField(name = "关联仓库/服务商ID", primaryKey = true, order = 1)
        private Long id;
        @ChangeField(name = "关联仓库/服务商编码", compare = true, order = 2)
        private String code;
        @ChangeField(name = "关联仓库/服务商名称", compare = true, order = 3)
        private String name;
    }

}
