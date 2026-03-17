package org.bsq.tms.fee.modules.ecang.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 易仓仓库渠道映射表
 *
 * @TableName ec_channel_warehouse_bind
 */
@TableName(value = "ec_channel_warehouse_bind")
@Data
public class EcChannelWarehouseBind {

    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 服务商名称
     */
    private String serviceName;

    /**
     * 仓库代码
     */
    private String warehouseCode;

    /**
     * 渠道
     */
    private String channel;

    /**
     * 易仓渠道（对应易仓接口的productCode）
     */
    private String ecChannel;

    /**
     * 1已删除,0未删除
     */
    private Integer isDeleted;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 修改人
     */
    private String updatedBy;

    /**
     * 修改时间
     */
    private Date updatedTime;
}

