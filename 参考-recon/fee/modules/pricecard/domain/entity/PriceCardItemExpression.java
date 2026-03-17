package org.bsq.tms.fee.modules.pricecard.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 价卡条件费用表达式表
 */
@Data
@TableName("price_card_item_expression")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class PriceCardItemExpression implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 价卡类型：WAREHOUSE/TOB
     */
    @TableField("card_type")
    private String cardType;

    /**
     * 关联费用项ID
     */
    @TableField("card_item_id")
    private Long cardItemId;

    /**
     * 条件编码（英文变量名）
     */
    @TableField("condition_code")
    private String conditionCode;

    /**
     * 条件中文名称
     */
    @TableField("condition_name_cn")
    private String conditionNameCn;

    /**
     * 条件表达式(原始值)
     */
    @TableField("condition_expression_name")
    private String conditionExpressionName;

    /**
     * 条件表达式参数json
     */
    @TableField("condition_param")
    private String conditionParam;

    /**
     * 条件QLExpress表达式
     */
    @TableField("condition_expression_text")
    private String conditionExpressionText;

    /**
     * 排序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 创建时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("created_time")
    private Date createdTime;

    /**
     * 更新时间
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("updated_time")
    private Date updatedTime;

    /**
     * 创建人
     */
    @TableField("created_by")
    private String createdBy;

    /**
     * 更新人
     */
    @TableField("updated_by")
    private String updatedBy;

    /**
     * 是否删除：0-否，1-是
     */
    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}

