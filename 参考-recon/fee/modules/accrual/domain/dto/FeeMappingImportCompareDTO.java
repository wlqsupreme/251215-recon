package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.bsq.tms.common.log.annotation.ChangeField;
import org.bsq.tms.common.log.annotation.ChangeObject;

import java.io.Serializable;

/**
 * 费用映射导入对比DTO（用于操作日志）
 *
 * @author tms
 * @since 2025-11-18
 */
@Data
@EqualsAndHashCode
@ChangeObject(value = "费用映射明细", asTableRow = true)
public class FeeMappingImportCompareDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 服务商名称
     */
    @ChangeField(name = "易仓服务商", primaryKey = true, compare = true, order = 1)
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
     * 单位
     */
    @ChangeField(name = "单位", compare = true, order = 5)
    private String unit;

    /**
     * BSQ费用大类
     */
    @ChangeField(name = "BSQ费用大类", compare = true, order = 6)
    private String bsqFeeLevel1Name;

    /**
     * BSQ费用中类
     */
    @ChangeField(name = "BSQ费用中类", compare = true, order = 7)
    private String bsqFeeLevel2Name;

    /**
     * BSQ费用计提最小维度
     */
    @ChangeField(name = "BSQ费用计提最小维度", compare = true, order = 8)
    private String bsqFeeMinDimensionName;

    /**
     * BSQ财务分类
     */
    @ChangeField(name = "BSQ财务分类", compare = true, order = 9)
    private String financeCategoryName;

    /**
     * 状态描述
     */
    @ChangeField(name = "状态", compare = true, order = 10)
    private String statusDesc;
}

