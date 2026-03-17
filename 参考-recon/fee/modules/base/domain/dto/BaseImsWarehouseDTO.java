package org.bsq.tms.fee.modules.base.domain.dto;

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
public class BaseImsWarehouseDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** IMS仓库Code */
    private String storeCode;

    /** 仓库代码 */
    private String warehouseCode;

    /**国家二字码**/
    private String countryIso2;
}

