package org.bsq.tms.fee.modules.base.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.*;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 基础配置-运输方式表
 *
 * @author tms
 * @since 2025-11-10
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_transport_mode")
@Schema(description = "基础配置-运输方式表")
public class BaseTransportMode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 运输方式ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "运输方式ID")
    private Long transportId;

    /**
     * 运输方式名称
     */
    @Schema(description = "运输方式名称")
    private String transportName;

    /**
     * 归属大类
     */
    @Schema(description = "归属大类")
    private String transportCategory;

    /**
     * 运输方式编码
     */
    @Schema(description = "运输方式编码")
    private String transportCode;

    /**
     * 自提(1是/0否)
     */
    @Schema(description = "自提(1是/0否)")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer selfDelivery;

    /**
     * 状态（1启用中/0不可用）
     */
    @Schema(description = "状态（1启用中/0不可用）")
    private Integer status;

    @Schema(description = "是否打托 1-打托,0-非打托")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer isPallet;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 修改人
     */
    @Schema(description = "修改人")
    private String updatedBy;

    /**
     * 修改时间
     */
    @Schema(description = "修改时间")
    private LocalDateTime updatedTime;
}

