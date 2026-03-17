package org.bsq.tms.fee.modules.ecang.domain.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AllotOrderTrialDTO {
    private Long id;

    @JSONField(name = "batch_no")
    private String batchNo;

    @JSONField(name = "user_account")
    private String userAccount;

    @JSONField(name = "order_sn")
    private String orderSn;

    @JSONField(name = "allot_rule_id")
    private Integer allotRuleId;

    @JSONField(name = "allot_rule_name")
    private String allotRuleName;

    @JSONField(name = "allot_level")
    private Integer allotLevel;

    @JSONField(name = "warehouse_id")
    private Integer warehouseId;

    @JSONField(name = "warehouse_code")
    private String warehouseCode;

    @JSONField(name = "warehouse_name")
    private String warehouseName;

    @JSONField(name = "shipping_method")
    private String shippingMethod;

    @JSONField(name = "shipping_method_name")
    private String shippingMethodName;

    @JSONField(name = "total_fee")
    private BigDecimal totalFee;

    @JSONField(name = "total_fee_currency_code")
    private String totalFeeCurrencyCode;

    @JSONField(name = "basic_fee")
    private BigDecimal basicFee;

    @JSONField(name = "basic_fee_currency_code")
    private String basicFeeCurrencyCode;

    @JSONField(name = "other_fee")
    private BigDecimal otherFee;

    @JSONField(name = "other_fee_currency_code")
    private String otherFeeCurrencyCode;

    @JSONField(name = "operating_fee")
    private BigDecimal operatingFee;

    @JSONField(name = "operating_fee_currency_code")
    private String operatingFeeCurrencyCode;

    @JSONField(name = "time_avg")
    private String timeAvg;

    @JSONField(name = "inventory_cycle")
    private String inventoryCycle;

    @JSONField(name = "sku_sellable_json")
    private String skuSellableJson;

    @JSONField(name = "trial_type")
    private Integer trialType;

    @JSONField(name = "remark")
    private String remark;

    @JSONField(name = "is_success")
    private Integer isSuccess;

    @JSONField(name = "operating_fee_json")
    private String operatingFeeJson;

    @JSONField(name = "price_trial_json")
    private String priceTrialJson;

    @JSONField(name = "execution_time")
    private String executionTime;

}
