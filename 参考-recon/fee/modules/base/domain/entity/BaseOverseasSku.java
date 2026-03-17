package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@TableName("base_overseas_sku")
@Data
public class BaseOverseasSku {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 海外仓sku
     */
    private String overseasSku;

    /**
     * 系统商品item
     */
    private String item;

    /**
     * 海外仓仓库编码例如:AUSLAX01
     */
    private String warehouseCode;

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
}
