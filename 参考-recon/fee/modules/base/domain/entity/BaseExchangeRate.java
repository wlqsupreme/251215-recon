package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 汇率
 */
@Data
@TableName("base_exchange_rate")
public class BaseExchangeRate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 部门内部标识
     */
    private Long internalId;

    /**
     * 基本货币
     */
    private String basecurrency;

    /**
     * 货币
     */
    private String transactioncurrency;

    /**
     * 汇率
     */
    private String exchangerate;

    /**
     * 生效日期
     */
    private LocalDateTime effectiveDate;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 来源系统创建时间
     */
    private LocalDateTime sourceCreatedTime;

    /**
     * 来源系统更新时间
     */
    private LocalDateTime sourceUpdatedTime;
}

