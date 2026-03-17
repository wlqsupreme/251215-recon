package org.bsq.tms.fee.modules.storage.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 系统配置表
 *
 * @TableName storage_system_config
 */
@TableName(value = "storage_system_config")
@Data
public class StorageSystemConfig implements Serializable {

    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 配置键（唯一标识）
     */
    private String configKey;

    /**
     * 配置值（JSON格式）
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Object configValue;

    /**
     * 配置分类：ALERT/FEISHU/SYSTEM
     */
    private String configType;

    /**
     * 配置说明
     */
    private String description;

    /**
     * 启用状态：0-停用, 1-启用
     */
    private Integer isEnabled;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 更新时间
     */
    private Date updatedTime;
}