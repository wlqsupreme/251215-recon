package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 倍思奇与易仓服务商绑定关系
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_bestqi_supplier_bind_ec")
@Schema(description = "倍思奇与易仓服务商绑定关系表")
public class BaseBestqiSupplierBindEc implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "易仓服务商ID")
    private Long baseSupplierId;

    @Schema(description = "倍思奇服务商ID")
    @com.baomidou.mybatisplus.annotation.TableField("bestqi_suppliper_id")
    private Long baseBestqiSupplierId;

    @Schema(description = "删除标志（0=未删除，1=已删除）")
    private Integer isDeleted;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;
}


