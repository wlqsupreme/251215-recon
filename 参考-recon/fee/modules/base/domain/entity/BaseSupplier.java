package org.bsq.tms.fee.modules.base.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 易仓服务商表
 *
 * @author tms
 * @since 2025-11-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_supplier")
@Schema(description = "易仓服务商表")
public class BaseSupplier implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 易仓服务商ID
     */
    @Schema(description = "易仓服务商ID")
    private Integer refrenceId;

    /**
     * 服务商代码
     */
    @Schema(description = "服务商代码")
    private String spCode;

    /**
     * 服务商名称
     */
    @Schema(description = "服务商名称")
    private String spName;

    /**
     * 平台来源 EC,TMS,OMS,NS
     */
    @Schema(description = "平台来源 EC,TMS,OMS,NS")
    private String sourcePlatform;

    /**
     * 状态：-1已废弃,0不可用,1可用
     */
    @Schema(description = "状态：-1已废弃,0不可用,1可用")
    private Integer status;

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
     * 删除标志（0=未删除，1=已删除）
     */
    @Schema(description = "删除标志（0=未删除，1=已删除）")
    private Integer isDeleted;
}

