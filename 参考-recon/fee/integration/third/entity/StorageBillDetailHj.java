package org.bsq.tms.fee.integration.third.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 恒健仓储费账单明细实体类
 * 根据实际API响应报文设计
 */
public class StorageBillDetailHj {

    private Long id;
    private String orgName;                    // 机构名称
    private String orgWarehouseCode;           // 机构仓库代码
    private String billNo;                     // 账单号
    private String transactionNo;              // 交易号
    private String settlementName;             // 结算名称
    private String lineCode;                   // 线路代码
    private String lineName;                   // 线路名称
    private String sku;                        // SKU
    private Double height;                     // 高度
    private Double length;                     // 长度
    private Double width;                      // 宽度
    private Double weight;                     // 重量
    private String inventoryType;              // 库存类型
    private String batchNo;                    // 批次号
    private String sourceNo;                   // 来源单号
    private Double storageDays;                // 存储天数
    private Integer inventoryQty;              // 库存数量
    private Double count;                      // 体积计费量
    private String unit;                       // 计费单位
    private Double cost;                       // 费用
    private String currency;                   // 货币
    private String settleRemark;               // 结算备注
    private String remark;                     // 备注
    private String errorMessage;               // 错误消息
    private LocalDateTime stockinAt;           // 入库时间
    private LocalDate snapshotAt;              // 快照时间
    private LocalDateTime chargeAt;            // 计费时间
    private LocalDateTime settlementAt;        // 结算时间
    private LocalDateTime bookAt;              // 记账时间
    private LocalDateTime createdAt;           // 创建时间
    private LocalDateTime updatedAt;           // 更新时间

    // 构造函数
    public StorageBillDetailHj() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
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

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Double getHeight() {
        return height;
    }

    public void setHeight(Double height) {
        this.height = height;
    }

    public Double getLength() {
        return length;
    }

    public void setLength(Double length) {
        this.length = length;
    }

    public Double getWidth() {
        return width;
    }

    public void setWidth(Double width) {
        this.width = width;
    }

    public Double getWeight() {
        return weight;
    }

    public void setWeight(Double weight) {
        this.weight = weight;
    }

    public String getInventoryType() {
        return inventoryType;
    }

    public void setInventoryType(String inventoryType) {
        this.inventoryType = inventoryType;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public String getSourceNo() {
        return sourceNo;
    }

    public void setSourceNo(String sourceNo) {
        this.sourceNo = sourceNo;
    }

    public Double getStorageDays() {
        return storageDays;
    }

    public void setStorageDays(Double storageDays) {
        this.storageDays = storageDays;
    }

    public Integer getInventoryQty() {
        return inventoryQty;
    }

    public void setInventoryQty(Integer inventoryQty) {
        this.inventoryQty = inventoryQty;
    }

    public Double getCount() {
        return count;
    }

    public void setCount(Double count) {
        this.count = count;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Double getCost() {
        return cost;
    }

    public void setCost(Double cost) {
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

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getStockinAt() {
        return stockinAt;
    }

    public void setStockinAt(LocalDateTime stockinAt) {
        this.stockinAt = stockinAt;
    }

    public LocalDate getSnapshotAt() {
        return snapshotAt;
    }

    public void setSnapshotAt(LocalDate snapshotAt) {
        this.snapshotAt = snapshotAt;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "StorageBillDetailHj{" +
                "id=" + id +
                ", orgName='" + orgName + '\'' +
                ", orgWarehouseCode='" + orgWarehouseCode + '\'' +
                ", billNo='" + billNo + '\'' +
                ", transactionNo='" + transactionNo + '\'' +
                ", settlementName='" + settlementName + '\'' +
                ", lineCode='" + lineCode + '\'' +
                ", lineName='" + lineName + '\'' +
                ", sku='" + sku + '\'' +
                ", height=" + height +
                ", length=" + length +
                ", width=" + width +
                ", weight=" + weight +
                ", inventoryType='" + inventoryType + '\'' +
                ", batchNo='" + batchNo + '\'' +
                ", sourceNo='" + sourceNo + '\'' +
                ", storageDays=" + storageDays +
                ", inventoryQty=" + inventoryQty +
                ", count=" + count +
                ", unit='" + unit + '\'' +
                ", cost=" + cost +
                ", currency='" + currency + '\'' +
                ", settleRemark='" + settleRemark + '\'' +
                ", remark='" + remark + '\'' +
                ", errorMessage='" + errorMessage + '\'' +
                ", stockinAt=" + stockinAt +
                ", snapshotAt=" + snapshotAt +
                ", chargeAt=" + chargeAt +
                ", settlementAt=" + settlementAt +
                ", bookAt=" + bookAt +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
} 