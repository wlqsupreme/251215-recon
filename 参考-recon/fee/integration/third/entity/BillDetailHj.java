package org.bsq.tms.fee.integration.third.entity;

import java.time.LocalDateTime;

/**
 * 恒健作业费账单明细实体类
 * 
 * 
 * 
 */
public class BillDetailHj {

    private Long id;
    private String orgName;                    // 机构名称
    private String orgWarehouseCode;           // 机构仓库代码
    private String billNo;                     // 账单号
    private String transactionNo;              // 交易号
    private String settlementName;             // 结算名称
    private String firstCategoryName;          // 一级类别名称
    private String secondCategoryName;         // 二级类别名称
    private String thirdCategoryName;          // 三级类别名称
    private String fourthCategoryName;         // 四级类别名称
    private String chargingCategoryName;       // 计费类别名称
    private String categoryUnit;               // 类别单位
    private String categoryValueLabel;         // 类别值标签
    private String categoryLabelCondition;     // 类别标签条件
    private String categoryOrderType;          // 类别订单类型
    private String categoryStandardValue;      // 类别标准值
    private String lineCode;                   // 线路代码
    private String lineName;                   // 线路名称
    private String sourceNo;                   // 来源单号
    private String relOrderNo;                 // 请单号
    private String platformOrderNo;            // 平台订单号
    private String trackingNo;                 // 跟踪号
    private String cartonQty;                  // 纸箱数量
    private String containerNo;                // 集装箱号
    private String relSku;                     // 相关SKU
    private String height;                     // 高度
    private String length;                     // 长度
    private String width;                      // 宽度
    private String qty;                        // 数量
    private String categoryQty;                // 类别数量
    private String weight;                     // 重量
    private String count;                      // 计数
    private String otherRate;                  // 其他费率
    private String cost;                       // 费用
    private String currency;                   // 货币
    private String settleRemark;               // 结算备注
    private String remark;                     // 备注
    private String meta;                       // 元数据
    private String errorMessage;               // 错误消息
    private LocalDateTime chargeAt;            // 计费时间
    private LocalDateTime settlementAt;        // 结算时间
    private LocalDateTime bookAt;              // 记账时间
    private LocalDateTime createdAt;           // 创建时间

    // 构造函数
    public BillDetailHj() {
        this.createdAt = LocalDateTime.now();
    }

    // Getter 和 Setter 方法
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrgName() {
        return orgName;
    }

    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }

    public String getOrgWarehouseCode() {
        return orgWarehouseCode;
    }

    public void setOrgWarehouseCode(String orgWarehouseCode) {
        this.orgWarehouseCode = orgWarehouseCode;
    }

    public String getBillNo() {
        return billNo;
    }

    public void setBillNo(String billNo) {
        this.billNo = billNo;
    }

    public String getTransactionNo() {
        return transactionNo;
    }

    public void setTransactionNo(String transactionNo) {
        this.transactionNo = transactionNo;
    }

    public String getSettlementName() {
        return settlementName;
    }

    public void setSettlementName(String settlementName) {
        this.settlementName = settlementName;
    }

    public String getFirstCategoryName() {
        return firstCategoryName;
    }

    public void setFirstCategoryName(String firstCategoryName) {
        this.firstCategoryName = firstCategoryName;
    }

    public String getSecondCategoryName() {
        return secondCategoryName;
    }

    public void setSecondCategoryName(String secondCategoryName) {
        this.secondCategoryName = secondCategoryName;
    }

    public String getThirdCategoryName() {
        return thirdCategoryName;
    }

    public void setThirdCategoryName(String thirdCategoryName) {
        this.thirdCategoryName = thirdCategoryName;
    }

    public String getFourthCategoryName() {
        return fourthCategoryName;
    }

    public void setFourthCategoryName(String fourthCategoryName) {
        this.fourthCategoryName = fourthCategoryName;
    }

    public String getChargingCategoryName() {
        return chargingCategoryName;
    }

    public void setChargingCategoryName(String chargingCategoryName) {
        this.chargingCategoryName = chargingCategoryName;
    }

    public String getCategoryUnit() {
        return categoryUnit;
    }

    public void setCategoryUnit(String categoryUnit) {
        this.categoryUnit = categoryUnit;
    }

    public String getCategoryValueLabel() {
        return categoryValueLabel;
    }

    public void setCategoryValueLabel(String categoryValueLabel) {
        this.categoryValueLabel = categoryValueLabel;
    }

    public String getCategoryLabelCondition() {
        return categoryLabelCondition;
    }

    public void setCategoryLabelCondition(String categoryLabelCondition) {
        this.categoryLabelCondition = categoryLabelCondition;
    }

    public String getCategoryOrderType() {
        return categoryOrderType;
    }

    public void setCategoryOrderType(String categoryOrderType) {
        this.categoryOrderType = categoryOrderType;
    }

    public String getCategoryStandardValue() {
        return categoryStandardValue;
    }

    public void setCategoryStandardValue(String categoryStandardValue) {
        this.categoryStandardValue = categoryStandardValue;
    }

    public String getLineCode() {
        return lineCode;
    }

    public void setLineCode(String lineCode) {
        this.lineCode = lineCode;
    }

    public String getLineName() {
        return lineName;
    }

    public void setLineName(String lineName) {
        this.lineName = lineName;
    }

    public String getSourceNo() {
        return sourceNo;
    }

    public void setSourceNo(String sourceNo) {
        this.sourceNo = sourceNo;
    }

    public String getRelOrderNo() {
        return relOrderNo;
    }

    public void setRelOrderNo(String relOrderNo) {
        this.relOrderNo = relOrderNo;
    }

    public String getPlatformOrderNo() {
        return platformOrderNo;
    }

    public void setPlatformOrderNo(String platformOrderNo) {
        this.platformOrderNo = platformOrderNo;
    }

    public String getTrackingNo() {
        return trackingNo;
    }

    public void setTrackingNo(String trackingNo) {
        this.trackingNo = trackingNo;
    }

    public String getCartonQty() {
        return cartonQty;
    }

    public void setCartonQty(String cartonQty) {
        this.cartonQty = cartonQty;
    }

    public String getContainerNo() {
        return containerNo;
    }

    public void setContainerNo(String containerNo) {
        this.containerNo = containerNo;
    }

    public String getRelSku() {
        return relSku;
    }

    public void setRelSku(String relSku) {
        this.relSku = relSku;
    }

    public String getHeight() {
        return height;
    }

    public void setHeight(String height) {
        this.height = height;
    }

    public String getLength() {
        return length;
    }

    public void setLength(String length) {
        this.length = length;
    }

    public String getWidth() {
        return width;
    }

    public void setWidth(String width) {
        this.width = width;
    }

    public String getQty() {
        return qty;
    }

    public void setQty(String qty) {
        this.qty = qty;
    }

    public String getCategoryQty() {
        return categoryQty;
    }

    public void setCategoryQty(String categoryQty) {
        this.categoryQty = categoryQty;
    }

    public String getWeight() {
        return weight;
    }

    public void setWeight(String weight) {
        this.weight = weight;
    }

    public String getCount() {
        return count;
    }

    public void setCount(String count) {
        this.count = count;
    }

    public String getOtherRate() {
        return otherRate;
    }

    public void setOtherRate(String otherRate) {
        this.otherRate = otherRate;
    }

    public String getCost() {
        return cost;
    }

    public void setCost(String cost) {
        this.cost = cost;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getSettleRemark() {
        return settleRemark;
    }

    public void setSettleRemark(String settleRemark) {
        this.settleRemark = settleRemark;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getMeta() {
        return meta;
    }

    public void setMeta(String meta) {
        this.meta = meta;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getChargeAt() {
        return chargeAt;
    }

    public void setChargeAt(LocalDateTime chargeAt) {
        this.chargeAt = chargeAt;
    }

    public LocalDateTime getSettlementAt() {
        return settlementAt;
    }

    public void setSettlementAt(LocalDateTime settlementAt) {
        this.settlementAt = settlementAt;
    }

    public LocalDateTime getBookAt() {
        return bookAt;
    }

    public void setBookAt(LocalDateTime bookAt) {
        this.bookAt = bookAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "BillDetailHj{" +
                "id=" + id +
                ", orgName='" + orgName + '\'' +
                ", orgWarehouseCode='" + orgWarehouseCode + '\'' +
                ", billNo='" + billNo + '\'' +
                ", transactionNo='" + transactionNo + '\'' +
                ", settlementName='" + settlementName + '\'' +
                ", firstCategoryName='" + firstCategoryName + '\'' +
                ", secondCategoryName='" + secondCategoryName + '\'' +
                ", thirdCategoryName='" + thirdCategoryName + '\'' +
                ", fourthCategoryName='" + fourthCategoryName + '\'' +
                ", chargingCategoryName='" + chargingCategoryName + '\'' +
                ", categoryUnit='" + categoryUnit + '\'' +
                ", categoryValueLabel='" + categoryValueLabel + '\'' +
                ", categoryLabelCondition='" + categoryLabelCondition + '\'' +
                ", categoryOrderType='" + categoryOrderType + '\'' +
                ", categoryStandardValue='" + categoryStandardValue + '\'' +
                ", lineCode='" + lineCode + '\'' +
                ", lineName='" + lineName + '\'' +
                ", sourceNo='" + sourceNo + '\'' +
                ", relOrderNo='" + relOrderNo + '\'' +
                ", platformOrderNo='" + platformOrderNo + '\'' +
                ", trackingNo='" + trackingNo + '\'' +
                ", cartonQty='" + cartonQty + '\'' +
                ", containerNo='" + containerNo + '\'' +
                ", relSku='" + relSku + '\'' +
                ", height='" + height + '\'' +
                ", length='" + length + '\'' +
                ", width='" + width + '\'' +
                ", qty='" + qty + '\'' +
                ", categoryQty='" + categoryQty + '\'' +
                ", weight='" + weight + '\'' +
                ", count='" + count + '\'' +
                ", otherRate='" + otherRate + '\'' +
                ", cost='" + cost + '\'' +
                ", currency='" + currency + '\'' +
                ", settleRemark='" + settleRemark + '\'' +
                ", remark='" + remark + '\'' +
                ", meta='" + meta + '\'' +
                ", errorMessage='" + errorMessage + '\'' +
                ", chargeAt=" + chargeAt +
                ", settlementAt=" + settlementAt +
                ", bookAt=" + bookAt +
                ", createdAt=" + createdAt +
                '}';
    }
} 