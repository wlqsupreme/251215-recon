package org.bsq.tms.fee.modules.reconciliation.processor;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffResult;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.*;

/**
 * 计提视角对账结果转换器
 * <p>
 * 根据字段对照表：计提视角字段的值优先取计提列的值，计提列没有配置对应的值，则取账单的值
 * 只负责数据转换，不负责保存
 */
@Slf4j
@Component
public class AccrualViewBuilder {

    /**
     * 构建计提视角对账结果对象
     *
     * @param message           对账任务消息
     * @param bill              账单对象（可选）
     * @param accrual           计提明细
     * @param snapshot          计提快照（用于 businessCode / accrualTime）
     * @param diffResult        差异结果
     * @param billNoResult      对账单号结果
     * @param billRecordContext 账单记录上下文
     * @return 计提视角对象（未保存）
     */
    public ReconAccrualView buildAccrualView(ReconTaskMessage message,
                                             StorageBillWide bill,
                                             FeeAccrualDetail accrual,
                                             FeeAccrualSnapshot snapshot,
                                             DiffResult diffResult,
                                             BillNoResolver.BillNoResult billNoResult,
                                             BillRecordContext billRecordContext,
                                             String accrualField) {
        if (accrual == null) {
            return null;
        }

        // 从上下文提取字段
        String ecmWarehouseCode = billRecordContext != null ? billRecordContext.ecmWarehouseCode : null;
        String bsqWarehouseCode = billRecordContext != null ? billRecordContext.bsqWarehouseCode : null;
        String postalCodeFromOrderPrice = billRecordContext != null ? billRecordContext.postalCodeFromOrderPrice : null;
        String ecmVendorCode = billRecordContext != null ? billRecordContext.ecmVendorCode : null;
        String payCompany = billRecordContext != null ? billRecordContext.payCompany : null;
        BaseSystemGoods baseSystemGoods = billRecordContext != null ? billRecordContext.baseSystemGoods : null;
        BaseChannelShop baseChannelShop = billRecordContext != null ? billRecordContext.baseChannelShop : null;
        String warehouseCountryCode = billRecordContext != null ? billRecordContext.warehouseCountryCode : null;
        String itemCode = billRecordContext != null ? billRecordContext.itemCode : null;
        String accrualDetailIds = billRecordContext != null ? billRecordContext.accrualDetailIds : null;
        String feeTypeLevel1FromMapping = billRecordContext != null ? billRecordContext.feeTypeLevel1 : null; // 费用类型一级（从费用映射表）
        String feeTypeLevel2FromMapping = billRecordContext != null ? billRecordContext.feeTypeLevel2 : null; // 费用类型二级（从费用映射表）
        String feeDimensionFromMapping = billRecordContext != null ? billRecordContext.feeDimension : null; // 费用维度（从费用映射表）

        String diffFlag = diffResult != null ? diffResult.getDiffFlag() : DiffType.NORMAL.getCode();
        ReconAccrualView v = new ReconAccrualView();

        // 处理空值情况
        accrual = accrual == null ? new FeeAccrualDetail() : accrual;
        snapshot = snapshot == null ? new FeeAccrualSnapshot() : snapshot;
        bill = bill == null ? new StorageBillWide() : bill;

        Long billId = bill.getId();
        Date accrualDate = Optional.ofNullable(accrual.getBillingDate())
                .map(localDate -> Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant()))
                .orElse(null);
        Date overseasOutboundTime = Optional.ofNullable(accrual.getOverseasOutboundTime())
                .map(ldt -> Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant()))
                .orElse(null);

        // 收件国家：优先计提，其次账单，再次仓库国家
        String recipientCountry = accrualFirst(accrual.getCountry(),
                bill != null ? bill.getRecipientCountryCode() : null);
        if (StringUtils.isBlank(recipientCountry)) {
            recipientCountry = warehouseCountryCode;
        }

        // 邮编：优先订单价格分析表，其次账单
        String postalCode = StringUtils.defaultIfBlank(postalCodeFromOrderPrice,
                bill != null ? bill.getRecipientPostalCode() : null);

        // 尺寸文本：优先 cm 文本，其次 inch 文本
        String dimensions = bill != null
                ? StringUtils.defaultIfBlank(bill.getDimensionsCmText(), bill.getDimensionsInchText())
                : null;

        // 服务商简称：优先计提侧服务商，其次账单服务商编码
        String providerShortName = accrualFirst(accrual.getServiceProvider(),
                bill != null ? bill.getVendorCode() : null);

        // 付款公司：优先外部映射值，其次计提中的付款公司
        String resolvedPayCompany = StringUtils.defaultIfBlank(payCompany, accrual.getPayCompany());

        // ===== 1. 关联主键 & 基础识别信息 =====
        v.setStorageBillWideId(billId); // 账单源表ID
        v.setSnapshotId(accrual.getSnapshotId());
        v.setFeeAccrualDetailId(accrual.getId()); // 计提源表ID
        v.setFeeAccrualDetailIds(accrualDetailIds);
        v.setProviderShortName(providerShortName); // 服务商简称
        // 计费时间：优先使用bill.getBillingTime()，如果为空则使用importYearMonth
        Date billingDate = null;
        if (bill != null) {
            billingDate = (bill.getBillingTime() != null) ?
                    bill.getBillingTime() :
                    bill.getImportYearMonth();
        }
        v.setBillingDate(billingDate);
        v.setAccrualDate(accrualDate);
        v.setAccrualTime(snapshot.getCalcTime()); // 计提时间
        v.setBusinessCode(snapshot.getBusinessCode()); // 业务编码
        v.setEcmWarehouseCode(ecmWarehouseCode);
        v.setBsqWarehouseCode(bsqWarehouseCode);
        v.setPostalCode(postalCode); // 邮编
        v.setInvoiceNo(bill != null ? bill.getInvoiceNo() : null); // 发票号
        v.setEcmVendorCode(ecmVendorCode);
        v.setBsqVendorCode(bill != null ? bill.getVendorCode() : null); // 倍思奇服务商代码
        v.setSheetName(bill != null ? bill.getSheetName() : null); // 账单 sheet 名
        v.setFeeType(bill != null ? bill.getFeeType() : null); // 费用类型
        v.setFeeName(bill != null ? bill.getFeeName() : null); // 费用名称
        v.setFeeItem(bill != null ? bill.getFeeItem() : null); // 费用项
        v.setReconBillNo(billNoResult != null ? billNoResult.getReconBillNo() : null); // 对账单号命中值
        v.setReconBillNoType(billNoResult != null ? billNoResult.getReconBillNoTypeCode() : null); // 对账单号来源字段（账单侧）
        // 计提侧字段：从外层传入，如果未传入则保持为 null（AccrualView 在没有匹配时允许为 null）
        v.setReconBillNoAccrualField(accrualField); // 对账单号来源字段（计提侧）
        v.setItem(accrualFirst(accrual.getItemCode(), itemCode)); // item：优先计提，其次传入的itemCode
        // 海外仓SKU：计提视角优先计提，其次账单
        v.setOverseasSku(accrualFirst(accrual.getOverseasSku(), bill != null ? bill.getOverseasSku() : null)); // 海外仓SKU
        v.setOverseasSkuBill(bill != null ? bill.getOverseasSku() : null); // 海外仓SKU（账单）
        v.setOverseasSkuAccrual(accrual != null ? accrual.getOverseasSku() : null); // 海外仓SKU（计提）
        // 费用类型信息：优先从费用映射表获取，其次从计提明细获取
        v.setFeeCategory(StringUtils.defaultIfBlank(feeTypeLevel1FromMapping, accrual.getFeeTypeLevel1())); // 费用大类
        v.setFeeSubCategory(StringUtils.defaultIfBlank(feeTypeLevel2FromMapping, accrual.getFeeTypeLevel2())); // 费用中类
        v.setFeeDimension(StringUtils.defaultIfBlank(feeDimensionFromMapping, accrual.getFeeDimension())); // 计提最小维度
        // 倍思奇费项编码：优先从上下文获取，其次从计提明细获取（feeDimension本身就是编码）
        v.setBsqFeeLevel1Code(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.bsqFeeLevel1Code : null,
                null)); // 倍思奇1级费项编码
        v.setBsqFeeLevel2Code(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.bsqFeeLevel2Code : null,
                null)); // 倍思奇2级费项编码
        v.setBsqFeeLevel3Code(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.bsqFeeLevel3Code : null,
                accrual.getFeeDimension())); // 倍思奇3级费项编码（feeDimension本身就是编码）
        v.setCarrier(accrual.getCarrier()); // 物流承运商
        v.setPlatformOrderNo(accrualFirst(accrual.getPlatformOrderNo(),
                bill != null ? bill.getPlatformOrderId() : null)); // 平台订单号：优先计提，其次账单
        v.setOutboundOrderNo(accrualFirst(accrual.getSystemOutboundNo(),
                bill != null ? bill.getOutboundOrderId() : null)); // 出库单号：优先计提，其次账单
        v.setReferenceOrderNo(bill != null ? bill.getReferenceOrderId() : null); // 参考单号
        v.setOverseasOrderNo(accrualFirst(accrual.getOverseasOrderNo(),
                bill != null ? bill.getOverseasWarehouseOrderId() : null)); // 海外仓单号：优先计提，其次账单
        v.setIsaNo(bill != null ? bill.getIsaProductStatus() : null); // ISA
        v.setTrackingNo(accrualFirst(accrual.getTrackingNo(),
                bill != null ? bill.getTrackingNumber() : null)); // 跟踪号：优先计提，其次账单
        v.setArnNo(null); // TODO ARN 号：暂未提供来源，需要确认数据来源
        v.setStatus("SUCCESS"); // 当前仅落成功记录
        v.setArchiveStatus(0); // 初始为未归档
        v.setProcessToken(null); // TODO 对账触发批次标识/幂等键：当前未设置，需要确认是否需要从message中获取
        v.setBillCurrency(bill != null ? bill.getCurrency() : null);
        v.setAccrualCurrency(accrual.getCurrency());
        // 统一展示币种：优先计提币种，其次账单币种
        v.setCurrency(StringUtils.defaultIfBlank(accrual.getCurrency(),
                bill != null ? bill.getCurrency() : null));
        v.setZoneAccrual(accrual.getZoneCode()); // 分区-计提
        v.setZoneBill(bill != null ? bill.getRecipientZone() : null); // 分区-账单
        v.setOrderTime(bill != null ? bill.getOrderTime() : null);
        v.setEstimatedPickupTime(bill != null ? bill.getEstimatedPickupTime() : null);
        v.setShippingTime(bill != null ? bill.getShippingTime() : null);
        v.setOverseasOutboundTime(overseasOutboundTime);
        // TODO 签收时间：当前使用海外仓出库时间，需要确认是否有专门的签收时间字段来源
        v.setReceiptTime(overseasOutboundTime);
        v.setStorageDays(bill != null && bill.getTempStorageDays() != null
                ? bill.getTempStorageDays().intValue() : 0);
        v.setSalesChannel(accrualFirst(accrual.getChannel(),
                bill != null ? bill.getSalesChannel() : null)); // 销售渠道：优先计提，其次账单
        v.setCustomerReturnOrderId(bill != null ? bill.getCustomerReturnOrderId() : null);
        v.setDimensions(dimensions); // 尺寸文本
        v.setThreeSideSumCm(bill != null ? bill.getThreeSideSumCm() : null); // 三边和
        v.setSpecification(bill != null ? bill.getSpecification() : null); // 规格
        v.setChargeableWeight(bill != null ? bill.getChargeableWeightKg() : null); // 计费重
        v.setRecipientCountry(recipientCountry); // 收件国家
        v.setChannel(accrualFirst(accrual.getTransportChannel(),
                bill != null ? bill.getChannelName() : null)); // 渠道：优先计提，其次账单
        v.setPayCompany(resolvedPayCompany); // 付款公司
        v.setBizTypeLevel1(accrual.getBizTypeLevel1());
        v.setBizTypeLevel2(accrual.getBizTypeLevel2());
        v.setBizTypeLevel3(accrual.getBizTypeLevel3());
        v.setTransportMode(accrual.getTransportMode());
        v.setTransportChannel(accrual.getTransportChannel());
        v.setContainerType(accrual.getContainerType());
        v.setContainerTypeBill(bill != null ? bill.getContainerType() : null); // 柜型（账单）
        v.setContainerTypeAccrual(accrual != null ? accrual.getContainerType() : null); // 柜型（计提）
        if (baseSystemGoods != null) {
            v.setProductLine(baseSystemGoods.getProductLine());
            v.setCategoryLevel1(baseSystemGoods.getBigType());
            v.setCategoryLevel3(baseSystemGoods.getSmallType());
            v.setModel(baseSystemGoods.getOldSku());
        } else {
            v.setProductLine(null);
            v.setCategoryLevel1(null);
            v.setCategoryLevel3(null);
            v.setModel(accrual.getModel()); // 如果baseSystemGoods为null，使用accrual的model
        }
        v.setOrderQuantity(accrual.getOrderQuantity() != null
                ? BigDecimal.valueOf(accrual.getOrderQuantity()) : null); // 订单数量
        v.setShopCode(accrual.getShopCode()); // 店铺编码
        if (baseChannelShop != null) {
            v.setShopName(baseChannelShop.getShopName());
            v.setShopEntity(baseChannelShop.getRegisteredCompany());
        } else {
            v.setShopName(null);
            v.setShopEntity(null);
        }
        v.setKeyBusinessCode(accrual.getSystemOutboundNo()); // 关键业务单号：使用计提的出库单号
        v.setStorageAgeDays(bill != null ? bill.getStorageAgeDays() : null); // 库龄：来自账单宽表
        v.setInventoryAgeBucket(accrual.getRentAgeBucket()); // 库龄段：来自计提表
        v.setDiffFlag(diffFlag);
        v.setUserTagged(0); // 默认系统打标
        v.setNote(null); // 备注留痕，默认空
        v.setId(null);
        v.setCreatedTime(null);
        v.setCreatedBy(null);
        v.setUpdatedTime(null);
        v.setUpdatedBy(null);
        v.setIsDeleted(0);

        // ===== 2. 差异对比. 数量 / 箱数 / SKU / 尺寸 / 体积 / 重量 / 单价 / 金额 =====
        // 数量差异：bill - accrual
        BigDecimal qtyBill = bill != null && bill.getPieceCount() != null
                ? BigDecimal.valueOf(bill.getPieceCount()) : null;
        BigDecimal qtyAccrual = accrual.getQuantity() != null
                ? BigDecimal.valueOf(accrual.getQuantity()) : null;
        v.setQtyBill(qtyBill);
        v.setQtyAccrual(qtyAccrual);
        v.setQtyDiff(calcDiff(qtyBill, qtyAccrual));

        // 箱数差异：bill - accrual
        BigDecimal boxBill = bill != null && bill.getBoxCount() != null
                ? BigDecimal.valueOf(bill.getBoxCount()) : null;
        BigDecimal boxAccrual = accrual.getBoxCount() != null
                ? BigDecimal.valueOf(accrual.getBoxCount()) : null;
        v.setBoxBill(boxBill);
        v.setBoxAccrual(boxAccrual);
        v.setBoxDiff(calcDiff(boxBill, boxAccrual));

        BigDecimal palletCountBill = bill != null && bill.getPalletCount() != null ? BigDecimal.valueOf(bill.getPalletCount()) : null;
        BigDecimal palletCountAccrual = accrual != null && accrual.getPalletCount() != null ? BigDecimal.valueOf(accrual.getPalletCount()) : null;
        v.setPalletCountBill(palletCountBill);
        v.setPalletCountAccrual(palletCountAccrual);
        v.setLabelCount(bill != null ? bill.getLabelCount() : null); // 贴标数

        // SKU差异：bill - accrual（计提视角特殊处理）
        BigDecimal skuBill = bill != null && bill.getSkuQuantity() != null
                ? BigDecimal.valueOf(bill.getSkuQuantity()) : null;
        // 计提SKU数：使用accrual.getProductLabel()转换（与账单视角保持一致）
        Long productLabel = safeToLong(accrual.getProductLabel());
        BigDecimal skuAccrual = productLabel != null ? BigDecimal.valueOf(productLabel) : null;
        v.setSkuBill(skuBill);
        v.setSkuAccrual(skuAccrual);
        v.setSkuDiff(calcDiff(skuBill, skuAccrual));

        // 尺寸差异：bill - accrual
        BigDecimal lengthBill = null;
        BigDecimal widthBill = null;
        BigDecimal heightBill = null;
        BigDecimal lengthAccrual = null;
        BigDecimal widthAccrual = null;
        BigDecimal heightAccrual = null;
        String unitType = null;
        if (bill != null) {
            if (bill.getLengthCm() != null || bill.getWidthCm() != null || bill.getHeightCm() != null) {
                unitType = UnitType.CM;
                lengthBill = bill.getLengthCm();
                widthBill = bill.getWidthCm();
                heightBill = bill.getHeightCm();
            } else {
                unitType = UnitType.INCH;
                lengthBill = bill.getLengthIn();
                widthBill = bill.getWidthIn();
                heightBill = bill.getHeightIn();
            }
        }
        // 根据单位类型选择对应的计提侧尺寸字段
        if (baseSystemGoods != null) {
            if (UnitType.CM.equals(unitType)) {
                lengthAccrual = baseSystemGoods.getInnerBoxLong();
                widthAccrual = baseSystemGoods.getInnerBoxWide();
                heightAccrual = baseSystemGoods.getInnerBoxHeight();
            } else {
                // INCH单位
                lengthAccrual = baseSystemGoods.getInnerBoxLongInch();
                widthAccrual = baseSystemGoods.getInnerBoxWideInch();
                heightAccrual = baseSystemGoods.getInnerBoxHeightInch();
            }
        }
        v.setLengthBill(lengthBill);
        v.setLengthAccrual(lengthAccrual);
        v.setLengthDiff(calcDiff(lengthBill, lengthAccrual));
        v.setLengthUnitType(unitType);

        v.setWidthBill(widthBill);
        v.setWidthAccrual(widthAccrual);
        v.setWidthDiff(calcDiff(widthBill, widthAccrual));
        v.setWidthUnitType(unitType);

        v.setHeightBill(heightBill);
        v.setHeightAccrual(heightAccrual);
        v.setHeightDiff(calcDiff(heightBill, heightAccrual));
        v.setHeightUnitType(unitType);

        // 体积差异（根据账单单位选择，优先cm3，否则inch3，统一到m³计算）
        String volumeUnitType = bill != null ? getVolumeUnit(bill) : null;
        BigDecimal volumeBill = bill != null ? getVolumeBill(bill) : null;
        BigDecimal volumeAccrual = accrual.getVolumeCbm() != null ? accrual.getVolumeCbm() : null;
        if (volumeUnitType != null && UnitType.INCH3.equals(volumeUnitType)) {
            volumeAccrual = convertVolumeToM3(volumeAccrual, volumeUnitType);
        }
        v.setVolumeBill(volumeBill);
        v.setVolumeAccrual(volumeAccrual);
        v.setVolumeUnitType(volumeUnitType);
        v.setVolumeDiff(calcDiff(volumeBill, volumeAccrual));

        // 重量差异（根据账单单位选择，优先kg，否则lbs）
        String weightUnitType = bill != null ? getWeightUnit(bill) : null;
        BigDecimal weightBill = bill != null ? getWeightBill(bill) : null;
        BigDecimal weightAccrual = null;
        if (UnitType.KG.equals(weightUnitType)) {
            weightAccrual = baseSystemGoods != null && baseSystemGoods.getWeight() != null ? baseSystemGoods.getWeight() : null;
        } else if (UnitType.LBS.equals(weightUnitType)) {
            weightAccrual = baseSystemGoods != null && baseSystemGoods.getInnerBoxGrossWeightLbs() != null ? baseSystemGoods.getInnerBoxGrossWeightLbs() : null;
        }
        v.setWeightBill(weightBill);
        v.setWeightAccrual(weightAccrual);
        v.setWeightUnitType(weightUnitType);
        v.setWeightDiff(calcDiff(weightBill, weightAccrual));

        // 单价差异：bill - accrual
        BigDecimal unitPriceBill = bill != null ? bill.getUnitPrice() : null;
        BigDecimal unitPriceAccrual = accrual.getUnitPrice();
        v.setUnitPriceBill(unitPriceBill);
        v.setUnitPriceAccrual(unitPriceAccrual);
        v.setUnitPriceDiff(calcDiff(unitPriceBill, unitPriceAccrual));

        // 金额差异：bill - accrual
        BigDecimal amountBill = safeToBigDecimal(bill != null ? bill.getAmount() : null);
        BigDecimal amountAccrual = safeToBigDecimal(accrual.getAmount());
        v.setAmountBill(amountBill);
        v.setAmountAccrual(amountAccrual);
        v.setAmountDiff(calcDiff(amountBill, amountAccrual));

        // 燃油费率差异
        BigDecimal fuelBill = safeToBigDecimal(bill != null ? bill.getFuelSurcharge() : null);
        BigDecimal fuelAccrual = null; // TODO 计提燃油费率字段待落地
        v.setFuelBill(fuelBill);
        v.setFuelAccrual(fuelAccrual);

        return v;
    }

}
