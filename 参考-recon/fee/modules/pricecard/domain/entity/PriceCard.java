package org.bsq.tms.fee.modules.pricecard.domain.entity;

import java.io.Serializable;
import java.util.Date;

import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;
import org.jeecg.bestqi.annotation.RealName;
import org.springframework.format.annotation.DateTimeFormat;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 价卡主表
 */
@Data
@TableName("price_card")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@ChangeObject
public class PriceCard implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @ChangeField(name = "价卡ID", compare = false, primaryKey = true, order = 1)
    private Long id;

    /**
     * 价卡类型：仓库价卡/TOB价卡
     */
    @TableField("card_type")
    private String cardType;

    /**
     * 价卡名称
     */
    @TableField("price_card_name")
    private String priceCardName;

    /**
     * 价卡版本号
     */
    @TableField("card_version")
    private String cardVersion;

    /**
     * 币种
     */
    @TableField("currency")
    private String currency;

    /**
     * 国家二字码: US/FR/DE
     */
    @TableField("country_code")
    private String countryCode;

    /**
     * 状态：-1-已废弃/0-不可用/1-启用中
     */
    @TableField("status")
    @ChangeField(name = "状态", compare = true, order = 2)
    private Integer status;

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
    @RealName
    private String createdBy;

    /**
     * 更新人
     */
    @TableField("updated_by")
    @RealName
    private String updatedBy;

    /**
     * 是否删除：0-否，1-是
     */
    @TableField("is_deleted")
    @TableLogic
    private Integer isDeleted;
}

