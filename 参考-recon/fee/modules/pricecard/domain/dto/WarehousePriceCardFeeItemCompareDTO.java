package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.math.BigDecimal;
import java.util.List;

@Data
@ChangeObject(value = "费用项明细列表", asTableRow = true)
public class WarehousePriceCardFeeItemCompareDTO {
    /**
     * 主键ID（编辑时必传，新增时不传）
     */
    @ChangeField(name = "费用项明细ID", primaryKey = true, order = 1)
    private Long id;

    /**
     * 费项分类：入库费/仓租费/出库费
     */
    @ChangeField(name = "费项分类", compare = true, order = 2, dictType = "price_card_fee_category")
    private String feeCategory;

    /**
     * 费用项
     */
    @ChangeField(name = "费用项", compare = true, order = 3, dictType = "price_card_fee_item")
    private String feeItem;

    /**
     * 入库属性：标准/退货
     */
    @ChangeField(name = "入库属性", compare = true, order = 4, dictType = "price_card_inbound_attribute")
    private String inboundAttr;

    /**
     * 国际运输方式：整柜/散货
     */
    @ChangeField(name = "国际运输方式", compare = true, order = 5, dictType = "price_card_international_transport")
    private String transportMode;

    /**
     * 入库方式：托盘/按箱
     */
    @ChangeField(name = "入库方式", compare = true, order = 6, dictType = "price_card_inbound_method")
    private String inboundMode;

    /**
     * 库存类型：良品/不良品
     */
    @ChangeField(name = "库存类型", compare = true, order = 7, dictType = "price_card_inventory_type")
    private String inventoryType;

    /**
     * 派送方式：快递/卡派
     */
    @ChangeField(name = "派送方式", compare = true, order = 8, dictType = "price_card_delivery_method")
    private String deliveryMode;

    /**
     * 订单属性：to C/to B/销毁
     */
    @ChangeField(name = "订单属性", compare = true, order = 9, dictType = "price_card_order_attribute")
    private String orderAttr;

    /**
     * 收费金额1
     */
    @ChangeField(name = "收费金额1", compare = true, order = 10)
    private BigDecimal chargedAmount1;

    /**
     * 计费单位1
     */
    @ChangeField(name = "计费单位1", compare = true, order = 11)
    private String billingUnit1;

    /**
     * 收费金额2
     */
    @ChangeField(name = "收费金额2", compare = true, order = 12)
    private BigDecimal chargedAmount2;

    /**
     * 计费单位2
     */
    @ChangeField(name = "计费单位2", compare = true, order = 13)
    private String billingUnit2;

    /**
     * 封顶费
     */
    @ChangeField(name = "封顶费", compare = true, order = 14)
    private BigDecimal maxCharge;

    /**
     * 是否参与分仓分渠道：0-否，1-是
     */
    private Integer participateAllocation;

    @ChangeField(name = "是否参与分仓分渠道", compare = true, order = 15)
    private String participateAllocationStr;

    /**
     * 计费条件列表
     */
    @ChangeField(name = "计费条件列表", compare = true, order = 16)
    private List<WarehousePriceCardFeeItemConditionCompareDTO> conditions;
}
