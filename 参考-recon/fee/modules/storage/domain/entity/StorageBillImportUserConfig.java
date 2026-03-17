package org.bsq.tms.fee.modules.storage.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;

/**
 * 仓租/账单导入用户配置
 * @TableName storage_bill_import_user_config
 */
@TableName(value ="storage_bill_import_user_config")
@Data
public class StorageBillImportUserConfig {
    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;


    /**
     * 配置类型：BILL/RENT
     */
    private String configType;

    /**
     * 服务商编码
     */
    private String vendorCode;

    /**
     * 服务商名称（冗余）
     */
    private String vendorName;

    /**
     * Sheet 名称或配置分组
     */
    private String sheetName;

    /**
     * 用户保存的配置(JSON数组)
     */
    private Object configPayload;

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
     * 逻辑删除标识：0-正常 1-删除
     */
    private Integer isDeleted;
}