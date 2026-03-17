package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * TMS仓库表
 *
 * @author tms
 * @since 2024-10-09
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_warehouse")
@Schema(description = "TMS仓库表")
public class BaseWarehouse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 仓库代码
     */
    @Schema(description = "仓库代码")
    private String warehouseCode;

    /**
     * 仓库名称
     */
    @Schema(description = "仓库名称")
    private String warehouseDesc;

    /**
     * ims仓库代码
     */
    @Schema(description = "ims仓库代码")
    private String storeCode;

    /**
     * 仓库类型：0标准，1中转
     */
    @Schema(description = "仓库类型：0标准，1中转")
    private Integer warehouseType;

    /**
     * 状态：-1已废弃,0不可用,1可用
     */
    @Schema(description = "状态：-1已废弃,0不可用,1可用")
    private Integer warehouseStatus;

    /**
     * 运营方式：0自营,1第三方
     */
    @Schema(description = "运营方式：0自营,1第三方")
    private Integer warehouseVirtual;

    /**
     * 第三方仓储服务
     */
    @Schema(description = "第三方仓储服务")
    private String warehouseService;

    /**
     * 是否需要头程（应用于库存成本是否包含头程费用）:0否,1是
     */
    @Schema(description = "是否需要头程：0否,1是")
    private Integer isTransfer;

    /**
     * 国家二字码
     */
    @Schema(description = "国家二字码")
    private String countryCode;

    /**
     * 国家ID
     */
    @Schema(description = "国家ID")
    private Integer countryId;

    /**
     * 省份
     */
    @Schema(description = "省份")
    private String state;

    /**
     * 城市
     */
    @Schema(description = "城市")
    private String city;

    /**
     * 联系人
     */
    @Schema(description = "联系人")
    private String contacter;

    /**
     * 公司名称
     */
    @Schema(description = "公司名称")
    private String company;

    /**
     * 电话
     */
    @Schema(description = "电话")
    private String phoneNo;

    /**
     * 地址1
     */
    @Schema(description = "地址1")
    private String streetAddress1;

    /**
     * 地址2
     */
    @Schema(description = "地址2")
    private String streetAddress2;

    /**
     * 邮编
     */
    @Schema(description = "邮编")
    private String postcode;

    /**
     * 门牌号
     */
    @Schema(description = "门牌号")
    private String streetNumber;

    /**
     * 添加时间
     */
    @Schema(description = "添加时间")
    private LocalDateTime warehouseAddTime;

    /**
     * 最后更新时间
     */
    @Schema(description = "最后更新时间")
    private LocalDateTime warehouseUpdateTime;

    /**
     * 平台来源 EC,TMS,OMS,NS
     */
    @Schema(description = "平台来源 EC,TMS,OMS,NS")
    private String sourcePlatform;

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

    private Integer isDeleted;


    /**
     * 倍思奇服务商名称（关联base_bestqi_supplier表）
     */
    @TableField(exist = false)
    private String bestqiSupplierName;


    /**
     * 付款公司
     */
    @TableField(exist = false)
    private String payCompanyName;


    /**
     * 币种
     */
    @TableField(exist = false)
    private String currencyCode;
}

