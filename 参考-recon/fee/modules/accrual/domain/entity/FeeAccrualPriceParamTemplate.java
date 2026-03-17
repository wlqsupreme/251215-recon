package org.bsq.tms.fee.modules.accrual.domain.entity;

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
 * 价卡参数模板
 *
 * @author tms
 * @since 2025-11-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("fee_accrual_price_param_template")
@Schema(description = "价卡参数模板")
public class FeeAccrualPriceParamTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 模板ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "模板ID")
    private Long id;

    /**
     * 适用场景 OUTBOUND/INBOUND/RENT/TAIL
     */
    @Schema(description = "适用场景 OUTBOUND/INBOUND/RENT/TAIL")
    private String scene;

    /**
     * 费用细项编码
     */
    @Schema(description = "费用细项编码")
    private String feeItem;

    /**
     * 参数名
     */
    @Schema(description = "参数名")
    private String paramName;

    /**
     * 是否必填 1/0
     */
    @Schema(description = "是否必填 1/0")
    private Integer requiredFlag;

    /**
     * 默认值
     */
    @Schema(description = "默认值")
    private String defaultValue;

    /**
     * 校验函数
     */
    @Schema(description = "校验函数")
    private String validator;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

    /**
     * 状态 ENABLED/DISABLED
     */
    @Schema(description = "状态 ENABLED/DISABLED")
    private String status;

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

