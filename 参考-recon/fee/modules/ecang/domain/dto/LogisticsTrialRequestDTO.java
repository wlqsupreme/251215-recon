package org.bsq.tms.fee.modules.ecang.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 物流试算请求DTO
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Data
@Schema(description = "物流试算请求参数")
public class LogisticsTrialRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 产品代码/物流产品
     */
    @Schema(description = "产品代码/物流产品", example = "DHL-EXPRESS")
    private String productCode;

    /**
     * 客户编号
     */
    @Schema(description = "客户编号", example = "C001")
    private String customerNo;

    /**
     * 货物类型
     */
    @Schema(description = "货物类型（1-普货，2-特货）", example = "1")
    private Integer goodsType;

    /**
     * 订单重量（KG）
     */
    @Schema(description = "订单重量（单位：KG）", example = "5.5")
    private Double orderWeight;

    /**
     * 货币代码
     */
    @Schema(description = "货币代码", example = "CNY")
    private String currencyCode;

    /**
     * 签名服务
     */
    @Schema(description = "签名服务", example = "SIGNATURE")
    private String signatureService;

    /**
     * 保险价值
     */
    @Schema(description = "保险价值", example = "1000.00")
    private String insuranceValue;

    /**
     * 保险货币代码
     */
    @Schema(description = "保险货币代码", example = "USD")
    private String insuranceCurrencyCode;

    /**
     * 收发件人信息
     */
    @Schema(description = "收发件人信息")
    private ConsigneeShipperDTO consigneeShipper;

    /**
     * 箱子列表
     */
    @Schema(description = "箱子列表")
    private List<BoxDTO> boxList;

    /**
     * 货物列表
     */
    @Schema(description = "货物列表")
    private List<GoodsDTO> goodsList;

    /**
     * 收发件人信息DTO
     */
    @Data
    @Schema(description = "收发件人信息")
    public static class ConsigneeShipperDTO implements Serializable {
        
        private static final long serialVersionUID = 1L;

        // 收件人信息
        @Schema(description = "收件人姓名", example = "张三")
        private String consigneeName;
        
        @Schema(description = "收件人公司名称", example = "XX科技有限公司")
        private String consigneeCompanyName;
        
        @Schema(description = "收件人国家代码", example = "CN")
        private String consigneeCountryCode;
        
        @Schema(description = "收件人州/省", example = "广东省")
        private String consigneeStateOrProvince;
        
        @Schema(description = "收件人城市", example = "深圳市")
        private String consigneeCity;
        
        @Schema(description = "收件人区域", example = "南山区")
        private String consigneeArea;
        
        @Schema(description = "收件人地址1", example = "科技园南区")
        private String consigneeAddress1;
        
        @Schema(description = "收件人地址2", example = "深圳湾科技生态园")
        private String consigneeAddress2;
        
        @Schema(description = "收件人地址3", example = "10栋")
        private String consigneeAddress3;
        
        @Schema(description = "收件人邮编", example = "518000")
        private String consigneePostCode;
        
        @Schema(description = "收件人电话", example = "13800138000")
        private String consigneePhone;
        
        @Schema(description = "收件人邮箱", example = "zhangsan@example.com")
        private String consigneeEmail;
        
        @Schema(description = "收件人门牌号", example = "1001")
        private String consigneeHouseNumber;
        
        @Schema(description = "收件人编号", example = "R001")
        private String consigneeCode;
        
        @Schema(description = "证件类型", example = "1")
        private Integer certificatesType;
        
        @Schema(description = "证件号码", example = "440300199001011234")
        private String certificatesNo;
        
        @Schema(description = "收件人税号类型", example = "1")
        private Integer consigneeTaxType;
        
        @Schema(description = "收件人税号", example = "91440300MA5XXXXX")
        private String consigneeTaxNo;

        // 发件人信息
        @Schema(description = "发件人姓名", example = "李四")
        private String shipperName;
        
        @Schema(description = "发件人公司名称", example = "YY贸易有限公司")
        private String shipperCompanyName;
        
        @Schema(description = "发件人国家代码", example = "US")
        private String shipperCountryCode;
        
        @Schema(description = "发件人州/省", example = "California")
        private String shipperStateOrProvince;
        
        @Schema(description = "发件人城市", example = "Los Angeles")
        private String shipperCity;
        
        @Schema(description = "发件人区域", example = "Downtown")
        private String shipperArea;
        
        @Schema(description = "发件人地址1", example = "123 Main Street")
        private String shipperAddress1;
        
        @Schema(description = "发件人地址2", example = "Suite 456")
        private String shipperAddress2;
        
        @Schema(description = "发件人地址3", example = "Building A")
        private String shipperAddress3;
        
        @Schema(description = "发件人邮编", example = "90001")
        private String shipperPostCode;
        
        @Schema(description = "发件人电话", example = "+1-213-555-0123")
        private String shipperPhone;
        
        @Schema(description = "发件人邮箱", example = "lisi@example.com")
        private String shipperEmail;
        
        @Schema(description = "发件人门牌号", example = "123")
        private String shipperHouseNumber;
        
        @Schema(description = "发件人编号", example = "S001")
        private String shipperCode;
    }

    /**
     * 箱子信息DTO
     */
    @Data
    @Schema(description = "箱子信息")
    public static class BoxDTO implements Serializable {
        
        private static final long serialVersionUID = 1L;

        @Schema(description = "箱子编号", example = "BOX001")
        private String boxNo;
        
        @Schema(description = "箱子重量（单位：KG）", example = "2.5")
        private Double boxWeight;
        
        @Schema(description = "箱子长度（单位：CM）", example = "30.0")
        private Double boxLength;
        
        @Schema(description = "箱子宽度（单位：CM）", example = "20.0")
        private Double boxWidth;
        
        @Schema(description = "箱子高度（单位：CM）", example = "15.0")
        private Double boxHeight;
        
        @Schema(description = "箱子体积（单位：立方米）", example = "0.009")
        private Double boxVolume;
    }

    /**
     * 货物信息DTO
     */
    @Data
    @Schema(description = "货物信息")
    public static class GoodsDTO implements Serializable {
        
        private static final long serialVersionUID = 1L;

        @Schema(description = "货物名称（中文）", example = "电子产品")
        private String goodsName;
        
        @Schema(description = "货物名称（英文）", example = "Electronic Product")
        private String goodsNameEn;
        
        @Schema(description = "申报单位", example = "PCS")
        private String declareUnit;
        
        @Schema(description = "数量", example = "10")
        private Integer quantity;
        
        @Schema(description = "货值", example = "999.99")
        private Double value;
        
        @Schema(description = "重量（单位：KG）", example = "1.5")
        private Double weight;
        
        @Schema(description = "货物备注信息", example = "易碎品，请轻拿轻放")
        private String goodsMessage;
        
        @Schema(description = "海关编码（HS Code）", example = "8517120000")
        private String hsCode;
        
        @Schema(description = "货物链接", example = "https://example.com/product/123")
        private String goodsLink;
        
        @Schema(description = "SKU编号", example = "SKU123456")
        private String sku;
        
        @Schema(description = "所属箱子编号", example = "BOX001")
        private String boxNo;
    }
}

