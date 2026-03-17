package org.bsq.tms.fee.modules.base.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 渠道-运输方式表
 *
 * @author tms
 * @since 2025-11-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_shipping_method")
@Schema(description = "渠道-运输方式表")
public class BaseShippingMethod implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 易仓运输方式ID
     */
    @Schema(description = "易仓运输方式ID")
    private Integer smId;

    /**
     * 运输方式代码
     */
    @Schema(description = "运输方式代码")
    private String smCode;

    /**
     * 运输方式名称
     */
    @Schema(description = "运输方式名称")
    private String smName;

    /**
     * 运输方式中文名称
     */
    @Schema(description = "运输方式中文名称")
    private String smNameCn;

    /**
     * 是否可跟踪 ，1：是，0：否
     */
    @Schema(description = "是否可跟踪 ，1：是，0：否")
    private Integer smIsTracking;

    /**
     * 运输方式代码分类
     */
    @Schema(description = "运输方式代码分类")
    private String smCodeClazz;

    /**
     * 易仓渠道Id
     */
    @Schema(description = "易仓渠道Id")
    private Integer scId;

    /**
     * 渠道代码
     */
    @Schema(description = "渠道代码")
    private String scCode;

    /**
     * 标签显示简码
     */
    @Schema(description = "标签显示简码")
    private String scShortName;

    /**
     * 渠道名称
     */
    @Schema(description = "渠道名称")
    private String scName;

    /**
     * 渠道英文名称
     */
    @Schema(description = "渠道英文名称")
    private String scNameEn;

    /**
     * API服务商产品代码
     */
    @Schema(description = "API服务商产品代码")
    private String aspCode;

    /**
     * 易仓服务商ID
     */
    @Schema(description = "易仓服务商ID")
    private Integer spId;

    /**
     * 承运商表主键-页面操作
     */
    @Schema(description = "承运商表主键-页面操作")
    private Long carrierId;

    /**
     * 平台来源 EC,TMS,OMS,NS
     */
    @Schema(description = "平台来源 EC,TMS,OMS,NS")
    private String sourcePlatform;

    /**
     * 退货费用规则 (运费倍数）-页面操作
     */
    @Schema(description = "退货费用规则 (运费倍数）-页面操作")
    private BigDecimal returnRate;

    /**
     * 状态：-1已废弃,0不可用,1可用
     */
    @Schema(description = "状态：-1已废弃,0不可用,1可用")
    private Integer status;

    /**
     * 来源系统创建时间
     */
    @Schema(description = "来源系统创建时间")
    private LocalDateTime sourceCreatedTime;

    /**
     * 来源系统更新时间
     */
    @Schema(description = "来源系统更新时间")
    private LocalDateTime sourceUpdatedTime;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 更新人
     */
    @Schema(description = "更新人")
    private String updatedBy;

    /**
     * 删除标志（0=未删除，1=已删除）
     */
    @Schema(description = "删除标志（0=未删除，1=已删除）")
    private Integer isDeleted;
}

