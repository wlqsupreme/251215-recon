package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 店铺表（简化字段，用于费用计提列表关联）
 * 对应表：base_channel_shop
 */
@TableName("base_channel_shop")
@Data
public class BaseChannelShop {

    private Long id;

    /**
     * 店铺代码
     */
    private String shopCode;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 店铺主体（注册公司）
     */
    private String registeredCompany;

    /**
     * 渠道code
     */
    private String channelCode;

    /**
     * 站点
     */
    private String station;

    /**
     * 状态 状态 1:已启用 2：已禁用
     */
    private String status;

    /**
     * 删除 1 是,0 否
     */
    private Integer isDeleted;
    /**
     * 站点二字码
     */
    private String stationCode;

    /**
     * 币种
     */
    private String currency;

    private Date sourceCreatedTime;

    private Date sourceUpdatedTime;
}


