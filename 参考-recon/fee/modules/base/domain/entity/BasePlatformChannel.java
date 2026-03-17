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
 * 渠道平台关系表
 *
 * @author tms
 * @since 2025-11-19
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_platform_channel")
@Schema(description = "渠道平台关系表")
public class BasePlatformChannel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 原表id
     */
    @Schema(description = "原表id")
    private Long referenceId;

    /**
     * 渠道id
     */
    @Schema(description = "渠道id")
    private Long platformId;

    /**
     * 渠道code
     */
    @Schema(description = "渠道code")
    private String channelCode;

    /**
     * 渠道名称
     */
    @Schema(description = "渠道名称")
    private String channelName;

    /**
     * 原表创建时间
     */
    @Schema(description = "原表创建时间")
    private LocalDateTime sourceCreatedTime;

    /**
     * 原表更新时间
     */
    @Schema(description = "原表更新时间")
    private LocalDateTime sourceUpdatedTime;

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
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;
}
