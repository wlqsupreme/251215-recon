package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 国家对应二字码的映射关系表
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_country")
@Schema(description = "国家对应二字码的映射关系表")
public class BaseCountry implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 国家（英文）
     */
    @Schema(description = "国家（英文）")
    private String countryEn;

    /**
     * 国家的中文
     */
    @Schema(description = "国家的中文")
    private String countryCn;

    /**
     * 国家的二字码
     */
    @Schema(description = "国家的二字码")
    private String countryIso2;

    /**
     * 币种
     */
    @Schema(description = "币种")
    private String currencyCode;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 创建人（feishuId）
     */
    @Schema(description = "创建人（feishuId）")
    private String createdBy;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    /**
     * 更新人（feishuId）
     */
    @Schema(description = "更新人（feishuId）")
    private String updatedBy;

    /**
     * 是否激活（1=是，0=否）
     */
    @Schema(description = "是否激活（1=是，0=否）")
    private Integer isActive;
}
