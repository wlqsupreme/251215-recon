package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * ToB价卡导入DTO
 */
@Data
public class TobPriceCardImportDTO {

    /**
     * 行号
     */
    private Integer rowIndex;

    /**
     * 起始仓FC code
     */
    private String originFcCode;

    /**
     * 目的仓FC code
     */
    private String destFcCode;

    /**
     * 运输方式
     */
    private String deliveryMode;

    /**
     * 运输方式Code
     */
    private String deliveryModeCode;

    /**
     * 发货模式
     */
    private String shippingMode;

    /**
     * 发货模式Code
     */
    private String shippingModeCode;

    /**
     * 托盘类型
     */
    private String palletType;

    /**
     * 托盘类型Code
     */
    private String palletTypeCode;

    /**
     * 数量范围
     */
    private String quantityRange;

    /**
     * 价格
     */
    private String price;

    /**
     * 单位
     */
    private String unit;

    /**
     * 币种
     */
    private String currency;

    /**
     * 生效日期
     */
    private String effectiveDate;

    /**
     * 校验错误信息列表
     */
    private List<String> errors = new ArrayList<>();

    /**
     * 添加错误信息
     */
    public void addError(String error) {
        this.errors.add(error);
    }

    /**
     * 是否有错误
     */
    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    /**
     * 获取所有错误信息
     */
    public String getErrorMessage() {
        return String.join("; ", errors);
    }
}

