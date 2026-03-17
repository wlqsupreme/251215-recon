package org.bsq.tms.fee.modules.base.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * IMS仓库信息表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("base_ims_warehouse")
public class BaseImsWarehouse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** IMS仓库Code */
    private String storeCode;

    /** 仓库代码 */
    private String warehouseCode;

    /** 海外仓编码 */
    private String overseasWarehouseCode;

    /** 是否主仓库 1-是 0-否 */
    private Integer isMain;

    /** 创建时间 */
    private LocalDateTime createdTime;

    /** 更新时间 */
    private LocalDateTime updatedTime;

    /** 创建人 */
    private String createdBy;

    /** 更新人 */
    private String updatedBy;

    /** 来源系统创建时间 */
    private LocalDateTime sourceCreatedTime;

    /** 来源系统更新时间 */
    private LocalDateTime sourceUpdatedTime;

    /** 删除标志（0=未删除，1=已删除） */
    private Integer isDeleted;
    /**国家二字码**/
    private String countryIso2;
}

