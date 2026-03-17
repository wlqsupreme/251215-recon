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
 * 系统商品SKU老型号关联表
 *
 * @author tms
 * @since 2024-12-14
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_system_goods_model_relation")
@Schema(description = "系统商品SKU老型号关联表")
public class BaseSystemGoodsModelRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 系统商品SKU
     */
    @Schema(description = "系统商品SKU")
    private String systemSku;

    /**
     * 系统商品主键Id
     */
    @Schema(description = "系统商品主键Id")
    private String systemSkuId;

    /**
     * 站点国家
     */
    @Schema(description = "站点国家")
    private String country;

    /**
     * 老型号
     */
    @Schema(description = "老型号")
    private String oldModel;

    /**
     * 老型号NS Id
     */
    @Schema(description = "老型号NS Id")
    private String internalId;

    /**
     * 出口国
     */
    @Schema(description = "出口国")
    private String exportingCountry;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createdBy;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    /**
     * 更改人
     */
    @Schema(description = "更改人")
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
