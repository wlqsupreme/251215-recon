package org.bsq.tms.fee.modules.reconciliation.processor;

import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.springframework.stereotype.Component;

/**
 * 从账单视图创建计提视图的转换器
 * <p>
 * 将成功的账单对账记录复制到计提对账中
 * 只负责数据转换，不负责保存
 */
@Slf4j
@Component
public class AccrualViewFromBillViewBuilder {

    /**
     * 从账单视图创建计提视图
     *
     * @param billView 账单视图
     * @return 计提视图（未保存）
     */
    public ReconAccrualView buildAccrualViewFromBillView(ReconBillView billView) {
        if (billView == null) {
            return null;
        }

        ReconAccrualView accrualView = new ReconAccrualView();

        // 复制所有字段
        accrualView.setStorageBillWideId(billView.getStorageBillWideId());
        accrualView.setSnapshotId(billView.getSnapshotId());
        accrualView.setFeeAccrualDetailId(billView.getFeeAccrualDetailId());
        accrualView.setFeeAccrualDetailIds(billView.getFeeAccrualDetailIds());
        accrualView.setProviderShortName(billView.getProviderShortName());
        accrualView.setBillingDate(billView.getBillingDate());
        accrualView.setAccrualDate(billView.getAccrualDate());
        accrualView.setBusinessCode(billView.getBusinessCode());
        accrualView.setAccrualTime(billView.getAccrualTime());
        accrualView.setEcmWarehouseCode(billView.getEcmWarehouseCode());
        accrualView.setBsqWarehouseCode(billView.getBsqWarehouseCode());
        accrualView.setPostalCode(billView.getPostalCode());
        accrualView.setInvoiceNo(billView.getInvoiceNo());
        accrualView.setEcmVendorCode(billView.getEcmVendorCode());
        accrualView.setBsqVendorCode(billView.getBsqVendorCode());
        accrualView.setSheetName(billView.getSheetName());
        accrualView.setFeeType(billView.getFeeType());
        accrualView.setFeeItem(billView.getFeeItem());
        accrualView.setFeeName(billView.getFeeName());
        accrualView.setReconBillNo(billView.getReconBillNo());
        accrualView.setReconBillNoType(billView.getReconBillNoType());
        accrualView.setReconBillNoAccrualField(billView.getReconBillNoAccrualField());
        accrualView.setItem(billView.getItem());
        accrualView.setFeeDimension(billView.getFeeDimension());
        accrualView.setCarrier(billView.getCarrier());
        accrualView.setPlatformOrderNo(billView.getPlatformOrderNo());
        accrualView.setOverseasSku(billView.getOverseasSku());
        accrualView.setOverseasSkuBill(billView.getOverseasSkuBill());
        accrualView.setOverseasSkuAccrual(billView.getOverseasSkuAccrual());
        accrualView.setOutboundOrderNo(billView.getOutboundOrderNo());
        accrualView.setReferenceOrderNo(billView.getReferenceOrderNo());
        accrualView.setOverseasOrderNo(billView.getOverseasOrderNo());
        accrualView.setIsaNo(billView.getIsaNo());
        accrualView.setArnNo(billView.getArnNo());
        accrualView.setTrackingNo(billView.getTrackingNo());
        accrualView.setStatus(billView.getStatus());
        accrualView.setProcessToken(null);

        // 复制数量、金额等字段
        accrualView.setQtyBill(billView.getQtyBill());
        accrualView.setQtyAccrual(billView.getQtyAccrual());
        accrualView.setQtyDiff(billView.getQtyDiff());
        accrualView.setBoxBill(billView.getBoxBill());
        accrualView.setBoxAccrual(billView.getBoxAccrual());
        accrualView.setBoxDiff(billView.getBoxDiff());
        accrualView.setPalletCountBill(billView.getPalletCountBill());
        accrualView.setPalletCountAccrual(billView.getPalletCountAccrual());
        accrualView.setLabelCount(billView.getLabelCount());
        accrualView.setSkuBill(billView.getSkuBill());
        accrualView.setSkuAccrual(billView.getSkuAccrual());
        accrualView.setSkuDiff(billView.getSkuDiff());
        accrualView.setLengthBill(billView.getLengthBill());
        accrualView.setLengthAccrual(billView.getLengthAccrual());
        accrualView.setLengthDiff(billView.getLengthDiff());
        accrualView.setLengthUnitType(billView.getLengthUnitType());
        accrualView.setWidthBill(billView.getWidthBill());
        accrualView.setWidthAccrual(billView.getWidthAccrual());
        accrualView.setWidthDiff(billView.getWidthDiff());
        accrualView.setWidthUnitType(billView.getWidthUnitType());
        accrualView.setHeightBill(billView.getHeightBill());
        accrualView.setHeightAccrual(billView.getHeightAccrual());
        accrualView.setHeightDiff(billView.getHeightDiff());
        accrualView.setHeightUnitType(billView.getHeightUnitType());
        accrualView.setVolumeBill(billView.getVolumeBill());
        accrualView.setVolumeAccrual(billView.getVolumeAccrual());
        accrualView.setVolumeDiff(billView.getVolumeDiff());
        accrualView.setVolumeUnitType(billView.getVolumeUnitType());
        accrualView.setWeightBill(billView.getWeightBill());
        accrualView.setWeightAccrual(billView.getWeightAccrual());
        accrualView.setWeightDiff(billView.getWeightDiff());
        accrualView.setWeightUnitType(billView.getWeightUnitType());
        accrualView.setUnitPriceBill(billView.getUnitPriceBill());
        accrualView.setUnitPriceAccrual(billView.getUnitPriceAccrual());
        accrualView.setUnitPriceDiff(billView.getUnitPriceDiff());
        accrualView.setAmountBill(billView.getAmountBill());
        accrualView.setAmountAccrual(billView.getAmountAccrual());
        accrualView.setAmountDiff(billView.getAmountDiff());
        accrualView.setBillCurrency(billView.getBillCurrency());
        accrualView.setAccrualCurrency(billView.getAccrualCurrency());
        accrualView.setCurrency(billView.getCurrency());
        accrualView.setFeeSubCategory(billView.getFeeSubCategory());
        accrualView.setZoneBill(billView.getZoneBill());
        accrualView.setZoneAccrual(billView.getZoneAccrual());
        accrualView.setOrderTime(billView.getOrderTime());
        accrualView.setEstimatedPickupTime(billView.getEstimatedPickupTime());
        accrualView.setShippingTime(billView.getShippingTime());
        accrualView.setOverseasOutboundTime(billView.getOverseasOutboundTime());
        accrualView.setReceiptTime(billView.getReceiptTime());
        accrualView.setStorageDays(billView.getStorageDays());
        accrualView.setSalesChannel(billView.getSalesChannel());
        accrualView.setCustomerReturnOrderId(billView.getCustomerReturnOrderId());
        accrualView.setDimensions(billView.getDimensions());
        accrualView.setThreeSideSumCm(billView.getThreeSideSumCm());
        accrualView.setSpecification(billView.getSpecification());
        accrualView.setChargeableWeight(billView.getChargeableWeight());
        accrualView.setRecipientCountry(billView.getRecipientCountry());
        accrualView.setChannel(billView.getChannel());
        accrualView.setFuelBill(billView.getFuelBill());
        accrualView.setFuelAccrual(billView.getFuelAccrual());
        accrualView.setPayCompany(billView.getPayCompany());
        accrualView.setBizTypeLevel1(billView.getBizTypeLevel1());
        accrualView.setBizTypeLevel2(billView.getBizTypeLevel2());
        accrualView.setBizTypeLevel3(billView.getBizTypeLevel3());
        accrualView.setTransportMode(billView.getTransportMode());
        accrualView.setTransportChannel(billView.getTransportChannel());
        accrualView.setContainerType(billView.getContainerType());
        accrualView.setContainerTypeBill(billView.getContainerTypeBill());
        accrualView.setContainerTypeAccrual(billView.getContainerTypeAccrual());
        accrualView.setProductLine(billView.getProductLine());
        accrualView.setCategoryLevel1(billView.getCategoryLevel1());
        accrualView.setCategoryLevel3(billView.getCategoryLevel3());
        accrualView.setModel(billView.getModel());
        accrualView.setOrderQuantity(billView.getOrderQuantity());
        accrualView.setShopCode(billView.getShopCode());
        accrualView.setShopName(billView.getShopName());
        accrualView.setShopEntity(billView.getShopEntity());
        accrualView.setKeyBusinessCode(billView.getKeyBusinessCode());
        accrualView.setStorageAgeDays(billView.getStorageAgeDays());
        accrualView.setInventoryAgeBucket(billView.getInventoryAgeBucket());
        accrualView.setFeeCategory(billView.getFeeCategory());
        accrualView.setBsqFeeLevel1Code(billView.getBsqFeeLevel1Code());
        accrualView.setBsqFeeLevel2Code(billView.getBsqFeeLevel2Code());
        accrualView.setBsqFeeLevel3Code(billView.getBsqFeeLevel3Code());
        accrualView.setDiffFlag(billView.getDiffFlag());
        accrualView.setNote(billView.getNote());

        // 设置固定值
        accrualView.setArchiveStatus(0);
        accrualView.setIsDeleted(0);

        return accrualView;
    }
}

