package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 仓库 FC Code 信息表
 *
 * @TableName base_warehouse_fc_code
 */
@TableName(value = "base_warehouse_fc_code")
@Data
public class BaseWarehouseFcCode {
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 内部ID（ns内部id）
     */
    private Long internalId;

    /**
     * FC Code（仓库履约中心编码）
     */
    private String fcCode;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 收货人名称（最终收货人/Consignee）
     */
    private String ultimateConsignee;

    /**
     * 地址行（街道/道路/详细地址）
     */
    private String addr;

    /**
     * 门牌号
     */
    private String streetNo;

    /**
     * 区域（区/县/行政区）
     */
    private String district;

    /**
     * 城市
     */
    private String city;

    /**
     * 州/省
     */
    private String stateProvince;

    /**
     * 国家
     */
    private String country;

    /**
     * 邮政编码
     */
    private String postalCode;

    /**
     * 目的港建议（推荐的收货港口）
     */
    private String suggestedPort;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 更新时间
     */
    private Date updatedTime;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 来源系统创建时间
     */
    private Date sourceCreatedTime;

    /**
     * 来源系统更新时间
     */
    private Date sourceUpdatedTime;

    /**
     * 删除标志（0=未删除，1=已删除）
     */
    private Integer isDeleted;
}