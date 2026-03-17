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
 * Bestqi 供应商表
 *
 * @author tms
 * @since 2024-10-14
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_bestqi_supplier")
@Schema(description = "Bestqi供应商表")
public class BaseBestqiSupplier implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 内部ID（ns内部id）
     */
    @Schema(description = "内部ID（ns内部id）")
    private Long internalId;

    /**
     * 供应商代码
     */
    @Schema(description = "供应商代码")
    private String code;

    /**
     * 供应商简称
     */
    @Schema(description = "供应商简称")
    private String shortName;

    /**
     * 供应商全称
     */
    @Schema(description = "供应商全称")
    private String fullName;

    /**
     * 英文全名
     */
    @Schema(description = "英文全名")
    private String englishFullName;

    /**
     * 英文地址
     */
    @Schema(description = "英文地址")
    private String englishAddress;

    /**
     * 中文地址
     */
    @Schema(description = "中文地址")
    private String chineseAddress;

    /**
     * 主要子公司代码
     */
    @Schema(description = "主要子公司代码")
    private String companyCode;

    /**
     * 主要币种（如：CNY）
     */
    @Schema(description = "主要币种（如：CNY）")
    private String currencyCode;

    /**
     * 国家代码
     */
    @Schema(description = "国家代码")
    private String originalCountryCode;

    /**
     * 账期（如：月结45天）
     */
    @Schema(description = "账期（如：月结45天）")
    private String paymentDates;

    /**
     * 采购条款
     */
    @Schema(description = "采购条款")
    private String purchaseTerms;

    /**
     * 质检区域（south=南区，north=北区）
     */
    @Schema(description = "质检区域（south=南区，north=北区）")
    private String qcAreaCode;

    /**
     * 寻源小组负责人
     */
    @Schema(description = "寻源小组负责人")
    private String dmEmployeeNo;

    /**
     * 寻源经理
     */
    @Schema(description = "寻源经理")
    private String srcEmployeeNo;

    /**
     * 电子邮箱
     */
    @Schema(description = "电子邮箱")
    private String email;

    /**
     * 供应商类型(internal, fee, logistic, purchase)
     */
    @Schema(description = "供应商类型(internal, fee, logistic, purchase)")
    private String type;

    /**
     * 活动状态（F=活动，T=非活动）
     */
    @Schema(description = "活动状态（F=活动，T=非活动）")
    private String isInactive;

    /**
     * 删除标志（0=未删除，1=已删除）
     * 注意：不使用 @TableLogic，手动处理软删除
     */
    @Schema(description = "删除标志（0=未删除，1=已删除）")
    private Integer isDeleted;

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
     * 创建人（feishuId）
     */
    @Schema(description = "创建人（feishuId）")
    private String createdBy;

    /**
     * 更新人（feishuId）
     */
    @Schema(description = "更新人（feishuId）")
    private String updatedBy;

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
}

