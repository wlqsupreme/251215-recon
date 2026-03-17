package org.bsq.tms.fee.modules.reconciliation.domain.vo;

import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;

import java.util.Date;

/**
 * 账单记录级别上下文
 */
public class BillRecordContext {
    public String ecmWarehouseCode;
    public String bsqWarehouseCode;
    public String warehouseCountryCode;
    public String ecmVendorCode;
    public String payCompany;
    public String postalCodeFromOrderPrice;
    public BaseSystemGoods baseSystemGoods;
    public BaseChannelShop baseChannelShop;
    public String itemCode;
    public String accrualDetailIds;
    public String feeTypeLevel1;  // 费用类型一级（从费用映射表获取）
    public String feeTypeLevel2;  // 费用类型二级（从费用映射表获取）
    public String feeDimension;   // 费用维度/最小级费项（从费用映射表获取）
    // 倍思奇费项编码
    public String bsqFeeLevel1Code;  // 倍思奇1级费项编码
    public String bsqFeeLevel2Code;  // 倍思奇2级费项编码
    public String bsqFeeLevel3Code;  // 倍思奇3级费项编码

    public BillRecordContext() {
    }

    public BillRecordContext(String ecmWarehouseCode, String bsqWarehouseCode, String warehouseCountryCode,
                             String ecmVendorCode, String payCompany, String postalCodeFromOrderPrice,
                             BaseSystemGoods baseSystemGoods, BaseChannelShop baseChannelShop, String itemCode, String accrualDetailIds,
                             String feeTypeLevel1, String feeTypeLevel2, String feeDimension) {
        this.ecmWarehouseCode = ecmWarehouseCode;
        this.bsqWarehouseCode = bsqWarehouseCode;
        this.warehouseCountryCode = warehouseCountryCode;
        this.ecmVendorCode = ecmVendorCode;
        this.payCompany = payCompany;
        this.postalCodeFromOrderPrice = postalCodeFromOrderPrice;
        this.baseSystemGoods = baseSystemGoods;
        this.baseChannelShop = baseChannelShop;
        this.itemCode = itemCode;
        this.accrualDetailIds = accrualDetailIds;
        this.feeTypeLevel1 = feeTypeLevel1;
        this.feeTypeLevel2 = feeTypeLevel2;
        this.feeDimension = feeDimension;
    }
}