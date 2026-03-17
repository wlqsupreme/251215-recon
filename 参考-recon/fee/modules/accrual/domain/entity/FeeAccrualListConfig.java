package org.bsq.tms.fee.modules.accrual.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;

/**
 * 费用计提列表字段配置表
 */
@Data
@TableName("fee_accrual_list_config")
public class FeeAccrualListConfig {

    @TableId(type = IdType.AUTO)
    private Long configId;

    private String userId;

    private String templateName;

    private String columnsJson;

    private Integer defaultFlag;

    private Integer activeFlag;

    private String createdBy;

    private Date createdTime;

    private String updatedBy;

    private Date updatedTime;
}

