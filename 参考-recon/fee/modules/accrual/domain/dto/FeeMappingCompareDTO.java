package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

/**
 * 费用映射对比DTO（用于操作日志）
 *
 * @author tms
 * @since 2025-11-26
 */
@Data
@ChangeObject
public class FeeMappingCompareDTO {

    /**
     * 费用映射ID
     */
    @ChangeField(name = "费用映射ID", primaryKey = true, order = 0)
    private Long id;

    /**
     * 服务商名称
     */
    @ChangeField(name = "易仓服务商", compare = true, order = 1)
    private String spName;

    /**
     * 收费项目
     */
    @ChangeField(name = "收费项目", compare = true, order = 2)
    private String chargeItem;

    /**
     * 费用类型
     */
    @ChangeField(name = "费用类型", compare = true, order = 3)
    private String feeType;

    /**
     * 费用名称
     */
    @ChangeField(name = "费用名称", compare = true, order = 4)
    private String feeName;

    /**
     * 计费单位
     */
    @ChangeField(name = "计费单位", compare = true, order = 5)
    private String unit;

    /**
     * BSQ费用分类（完整路径：一级/二级/最小维度）
     */
    @ChangeField(name = "BSQ费用分类", compare = true, order = 6)
    private String bsqFeeCategoryPath;

    /**
     * BSQ财务分类（完整路径）
     */
    @ChangeField(name = "BSQ财务分类", compare = true, order = 7)
    private String financeCategoryPath;
}

