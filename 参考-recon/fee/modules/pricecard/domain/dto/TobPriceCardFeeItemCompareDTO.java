package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.math.BigDecimal;

/**
 * ToB价卡费用项明细对比DTO（用于操作日志）
 */
@Data
@ChangeObject(value = "ToB价卡费用项明细", asTableRow = true)
public class TobPriceCardFeeItemCompareDTO {

    /**
     * 主键ID
     */
    @ChangeField(name = "费用项明细ID", primaryKey = true, order = 1)
    private Long id;

    /**
     * 起始仓FC code
     */
    @ChangeField(name = "起始仓FC code", compare = true, order = 2)
    private String originFcCode;

    /**
     * 目的仓FC code
     */
    @ChangeField(name = "目的仓FC code", compare = true, order = 3)
    private String destFcCode;

    /**
     * 运输方式
     */
    @ChangeField(name = "派送方式", compare = true, order = 4, dictType = "price_card_tob_delivery_method")
    private String deliveryMode;

    /**
     * 发货模式
     */
    @ChangeField(name = "发货模式", compare = true, order = 5, dictType = "price_card_shipment_mode")
    private String shippingMode;

    /**
     * 托盘类型
     */
    @ChangeField(name = "托盘类型", compare = true, order = 6, dictType = "price_card_pallet_type")
    private String palletType;

    /**
     * 数量范围
     */
    @ChangeField(name = "数量范围", compare = true, order = 7)
    private String quantityRange;

    /**
     * 价格
     */
    @ChangeField(name = "价格", compare = true, order = 8)
    private BigDecimal price;

    /**
     * 单位
     */
    @ChangeField(name = "单位", compare = true, order = 9)
    private String unit;

    /**
     * 币种
     */
    @ChangeField(name = "币种", compare = true, order = 10)
    private String currency;

    /**
     * 生效日期
     */
    @ChangeField(name = "生效日期", compare = true, order = 11)
    private String effectiveDate;
}

