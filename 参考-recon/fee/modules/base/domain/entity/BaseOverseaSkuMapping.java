package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@TableName("base_oversea_sku_mapping")
@Data
public class BaseOverseaSkuMapping {

    private Long id;

    /**
     * item
     */
    private String item;

    /**
     * 规格型号
     */
    private String model;

    /**
     * 海外仓sku
     */
    private String overseasSku;

    /**
     * 状态 1 启用 0 禁用
     */
    private Integer mappingStatus;

    /**
     * 数据来源，1：IMS，2：导入
     */
    private Long dataSource;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新时间
     */
    private Date updatedTime;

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
}