package org.bsq.tms.fee.modules.ecang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@TableName("allot_order_trial")
@Data
public class AllotOrderTrial {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("batch_no")
    private String batchNo;

    @TableField("user_account")
    private String userAccount;

    @TableField("order_sn")
    private String orderSn;

    @TableField("allot_rule_id")
    private Integer allotRuleId;

    @TableField("allot_rule_name")
    private String allotRuleName;

    @TableField("allot_level")
    private Integer allotLevel;

    @TableField("warehouse_id")
    private Integer warehouseId;

    @TableField("warehouse_code")
    private String warehouseCode;

    @TableField("warehouse_name")
    private String warehouseName;

    @TableField("shipping_method")
    private String shippingMethod;

    @TableField("shipping_method_name")
    private String shippingMethodName;

    @TableField("total_fee")
    private BigDecimal totalFee;

    @TableField("total_fee_currency_code")
    private String totalFeeCurrencyCode;

    @TableField("basic_fee")
    private BigDecimal basicFee;

    @TableField("basic_fee_currency_code")
    private String basicFeeCurrencyCode;

    @TableField("other_fee")
    private BigDecimal otherFee;

    @TableField("other_fee_currency_code")
    private String otherFeeCurrencyCode;

    @TableField("operating_fee")
    private BigDecimal operatingFee;

    @TableField("operating_fee_currency_code")
    private String operatingFeeCurrencyCode;

    @TableField("time_avg")
    private String timeAvg;

    @TableField("inventory_cycle")
    private String inventoryCycle;

    @TableField("sku_sellable_json")
    private String skuSellableJson;

    @TableField("trial_type")
    private Integer trialType;

    @TableField("remark")
    private String remark;

    @TableField("is_success")
    private Integer isSuccess;

    @TableField("operating_fee_json")
    private String operatingFeeJson;

    @TableField("price_trial_json")
    private String priceTrialJson;

    @TableField("execution_time")
    private String executionTime;

    @TableField("created_time")
    private Date createdTime;

    @TableField("updated_time")
    private Date updatedTime;

    @TableField("created_by")
    private String createdBy;

    @TableField("updated_by")
    private String updatedBy;

    @TableField("is_deleted")
    private Integer isDeleted;
}
