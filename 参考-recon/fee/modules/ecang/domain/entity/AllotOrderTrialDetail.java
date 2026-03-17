package org.bsq.tms.fee.modules.ecang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@TableName("allot_order_trial_detail")
@Data
public class AllotOrderTrialDetail {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    @TableField("allot_order_trail_id")
    private Long allotOrderTrailId;

    @TableField("fee_type")
    private Integer feeType;

    @TableField("expense_type")
    private String expenseType;

    @TableField("expense_amount")
    private BigDecimal expenseAmount;

    @TableField("unit_price")
    private BigDecimal unitPrice;

    @TableField("currency_code")
    private String currencyCode;

    @TableField("currency_rate")
    private BigDecimal currencyRate;

    @TableField("rmb_amount")
    private BigDecimal rmbAmount;

    @TableField("remark")
    private String remark;

    @TableField("expense_type_dict_text")
    private String expenseTypeDictText;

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
