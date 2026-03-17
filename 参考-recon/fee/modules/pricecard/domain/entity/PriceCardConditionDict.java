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
 * 价卡计费条件字典表
 */
@Data
@TableName("price_card_condition_dict")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class PriceCardConditionDict implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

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
     * 条件类型：ENUM/RANGE/DATE_RANGE/BOOLEAN/NUMBER
     */
    @TableField("condition_type")
    private String conditionType;

    /**
     * 数据类型：STRING/NUMBER/DATE/BOOLEAN
     */
    @TableField("data_type")
    private String dataType;

    /**
     * 允许的枚举值（JSON数组）
     */
    @TableField("allowed_values")
    private String allowedValues;

    /**
     * 校验规则表达式
     */
    @TableField("validation_rule")
    private String validationRule;

    /**
     * 条件表达式模板
     */
    @TableField("condition_expression")
    private String conditionExpression;

    /**
     * 是否展示 0-展示 1-不展示
     */
    @TableField("display_type")
    private Integer displayType;


    /**
     * 是否启用 1-是 0-否
     */
    @TableField("enabled")
    private Integer enabled;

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
}

