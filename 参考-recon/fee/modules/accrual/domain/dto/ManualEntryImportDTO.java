package org.bsq.tms.fee.modules.accrual.domain.dto;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 费用补录导入DTO
 * 
 * @author tms
 * @since 2025-11-19
 */
@Data
public class ManualEntryImportDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 行号（Excel中的行号，用于错误提示）
     */
    private Integer rowIndex;

    /**
     * 错误信息列表
     */
    private List<String> errors = new ArrayList<>();

    // ========== 公共字段（主表字段） ==========
    
    /**
     * 计费时间*
     */
    private String billingDate;

    /**
     * 国家*
     */
    private String country;

    /**
     * 仓库*
     */
    private String warehouse;

    /**
     * 销售渠道*
     */
    private String channel;

    /**
     * 店铺
     */
    private String shop;

    /**
     * 币种*
     */
    private String currency;

    /**
     * 系统出库单号
     */
    private String systemOutboundNo;

    /**
     * 平台订单号
     */
    private String platformOrderNo;

    /**
     * 海外仓单号
     */
    private String overseasOrderNo;

    /**
     * isa号
     */
    private String isa;

    // ========== 明细字段 ==========

    /**
     * 海外仓SKU
     */
    private String overseasSku;

    /**
     * item*
     */
    private String item;

    /**
     * 一级业务类型*
     */
    private String bizTypeLevel1;

    /**
     * 二级业务类型*
     */
    private String bizTypeLevel2;

    /**
     * 三级业务类型*
     */
    private String bizTypeLevel3;

    /**
     * 一级费用类型
     */
    private String feeTypeLevel1;

    /**
     * 二级费用类型
     */
    private String feeTypeLevel2;

    /**
     * 计提费用项
     */
    private String feeTypeLevel3;

    /**
     * 计费数量*
     */
    private String quantity;

    /**
     * 单位*
     */
    private String unit;

    /**
     * 费用单价
     */
    private String unitPrice;

    /**
     * 总费用
     */
    private String totalAmount;

    /**
     * 备注
     */
    private String remark;

    // ========== 转换后的字段 ==========

    /**
     * 转换后的计费日期
     */
    private java.util.Date parsedBillingDate;

    /**
     * 转换后的国家代码（country_en）
     */
    private String countryCode;

    /**
     * 转换后的仓库代码
     */
    private String warehouseCode;

    /**
     * 转换后的渠道代码
     */
    private String channelCode;

    /**
     * 转换后的店铺代码
     */
    private String shopCode;

    /**
     * 转换后的计费数量
     */
    private BigDecimal parsedQuantity;

    /**
     * 转换后的费用单价
     */
    private BigDecimal parsedUnitPrice;

    /**
     * 转换后的总费用
     */
    private BigDecimal parsedTotalAmount;

    /**
     * 费用类型编码（一级）
     */
    private String feeTypeLevel1Code;

    /**
     * 费用类型编码（二级）
     */
    private String feeTypeLevel2Code;

    /**
     * 费用类型编码（三级）
     */
    private String feeTypeLevel3Code;

    /**
     * 业务类型编码（一级）
     */
    private String bizTypeLevel1Code;

    /**
     * 业务类型编码（二级）
     */
    private String bizTypeLevel2Code;

    /**
     * 业务类型编码（三级）
     */
    private String bizTypeLevel3Code;

    /**
     * Model（从base_oversea_sku_mapping获取）
     */
    private String model;

    /**
     * 添加错误信息
     */
    public void addError(String error) {
        if (this.errors == null) {
            this.errors = new ArrayList<>();
        }
        this.errors.add(error);
    }

    /**
     * 是否有错误
     */
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }

    /**
     * 获取错误信息字符串（带行号前缀）
     */
    public String getErrorsAsString() {
        if (errors == null || errors.isEmpty()) {
            return "";
        }
        return String.format("第%d行：%s", rowIndex, String.join("; ", errors));
    }

    /**
     * 转换为Excel DTO（用于错误文件导出）
     */
    public ManualEntryExcelDTO toExcelDTO() {
        ManualEntryExcelDTO excelDTO = new ManualEntryExcelDTO();
        excelDTO.setBillingDate(this.billingDate);
        excelDTO.setCountry(this.country);
        excelDTO.setWarehouse(this.warehouse);
        excelDTO.setChannel(this.channel);
        excelDTO.setShop(this.shop);
        excelDTO.setCurrency(this.currency);
        excelDTO.setSystemOutboundNo(this.systemOutboundNo);
        excelDTO.setPlatformOrderNo(this.platformOrderNo);
        excelDTO.setOverseasOrderNo(this.overseasOrderNo);
        excelDTO.setIsa(this.isa);
        excelDTO.setOverseasSku(this.overseasSku);
        excelDTO.setItem(this.item);
        excelDTO.setBizTypeLevel1(this.bizTypeLevel1);
        excelDTO.setBizTypeLevel2(this.bizTypeLevel2);
        excelDTO.setBizTypeLevel3(this.bizTypeLevel3);
        excelDTO.setFeeTypeLevel1(this.feeTypeLevel1);
        excelDTO.setFeeTypeLevel2(this.feeTypeLevel2);
        excelDTO.setFeeTypeLevel3(this.feeTypeLevel3);
        excelDTO.setQuantity(this.quantity);
        excelDTO.setUnit(this.unit);
        excelDTO.setTotalAmount(this.totalAmount);
        excelDTO.setRemark(this.remark);
        excelDTO.setErrorMessage(this.getErrorsAsString());
        return excelDTO;
    }
}
