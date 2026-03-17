package org.bsq.tms.fee.modules.reconciliation.processor;

import cn.hutool.core.collection.CollUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualDetail;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualSnapshot;
import org.bsq.tms.fee.modules.base.domain.entity.BaseChannelShop;
import org.bsq.tms.fee.modules.base.domain.entity.BaseSystemGoods;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconTaskMessage;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.BillRecordContext;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.DiffResult;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillWide;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.UnitType;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.accrualFirst;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.calcDiff;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.safeToLong;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.safeToBigDecimal;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.getVolumeBill;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.getVolumeUnit;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.getWeightBill;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.getWeightUnit;
import static org.bsq.tms.fee.modules.reconciliation.processor.ReconFieldMapper.convertVolumeToM3;

/**
 * 账单视角对账结果转换器
 * <p>
 * 根据字段对照表：账单视角字段的值取账单列的值，账单列没有配置对应的值，则取计提的值
 * 只负责数据转换，不负责保存
 */
@Slf4j
@Component
public class BillViewBuilder {

    /**
     * 构建账单视角对账结果对象
     *
     * @param message      对账任务消息
     * @param bill         账单对象
     * @param accrual      计提对象（已聚合，可为null）
     * @param diffResult   差异结果
     * @param billNoResult 对账单号结果
     * @return 账单视角对象（未保存）
     */
    /**
     * 构建账单视角对账结果对象
     */
    public ReconBillView buildBillView(ReconTaskMessage message,
                                       StorageBillWide bill,
                                       FeeAccrualDetail accrual,
                                       FeeAccrualSnapshot accrualSnapshot,
                                       DiffResult diffResult,
                                       BillNoResolver.BillNoResult billNoResult,
                                       BillRecordContext billRecordContext,
                                       String accrualField) {
        if (bill == null) {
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

        ReconBillView v = new ReconBillView();
        // 如果计提为空或计提ID为空，不设置计提对应的值，包括产品的值
        // 因为即使accrual不为null，也可能是一个空对象（id为null）
        boolean hasAccrual = accrual != null && accrual.getId() != null;

        Long billId = bill != null ? bill.getId() : null;
        String diffFlag = diffResult != null ? diffResult.getDiffFlag() : DiffType.NORMAL.getCode();
        Date accrualDate = hasAccrual ? Optional.ofNullable(accrual.getBillingDate()).map(localDate -> Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant())).orElse(null) : null;
        Date overseasOutboundTime = hasAccrual ? Optional.ofNullable(accrual.getOverseasOutboundTime()).map(ldt -> Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant())).orElse(null) : null;

        // 收件国家：优先账单，其次计提，再次仓库国家
        String recipientCountry = bill.getRecipientCountryCode();
        if (StringUtils.isBlank(recipientCountry)) {
            recipientCountry = hasAccrual ? StringUtils.defaultIfBlank(accrual.getCountry(), warehouseCountryCode) : warehouseCountryCode;
        }

        // 邮编：优先账单，其次订单价格分析表
        String postalCode = StringUtils.defaultIfBlank(bill.getRecipientPostalCode(), postalCodeFromOrderPrice);

        // 尺寸文本：优先 cm 文本，其次 inch 文本
        String dimensions = StringUtils.defaultIfBlank(bill.getDimensionsCmText(), bill.getDimensionsInchText());
        // 服务商简称：优先计提侧服务商，其次账单服务商编码
        String providerShortName = bill.getVendorName();

        // 付款公司：优先外部映射值，其次计提中的付款公司
        String resolvedPayCompany = hasAccrual ? StringUtils.defaultIfBlank(payCompany, accrual.getPayCompany()) : payCompany;

        // ===== 1. 关联主键 & 基础识别信息 =====
        v.setStorageBillWideId(billId); // 账单源表ID
        v.setSnapshotId(hasAccrual ? accrual.getSnapshotId() : null);
        v.setFeeAccrualDetailId(hasAccrual ? accrual.getId() : null); // 计提源表ID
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
        v.setAccrualTime(accrualSnapshot != null ? accrualSnapshot.getCalcTime() : null); // 计提时间
        v.setBusinessCode(accrualSnapshot != null ? accrualSnapshot.getBusinessCode() : null); // 业务编码
        v.setEcmWarehouseCode(ecmWarehouseCode);
        v.setBsqWarehouseCode(bsqWarehouseCode);
        v.setPostalCode(postalCode); // 邮编
        v.setInvoiceNo(bill.getInvoiceNo()); // 发票号
        v.setEcmVendorCode(ecmVendorCode);
        v.setBsqVendorCode(bill.getVendorCode()); // 倍思奇服务商代码
        v.setSheetName(bill.getSheetName()); // 账单 sheet 名
        v.setFeeType(bill.getFeeType()); // 费用类型
        v.setFeeName(bill.getFeeName()); // 费用名称
        v.setFeeItem(bill.getFeeItem());  // 费用项
        v.setReconBillNo(billNoResult != null ? billNoResult.getReconBillNo() : null); // 对账单号命中值
        v.setReconBillNoType(billNoResult != null ? billNoResult.getReconBillNoTypeCode() : null); // 对账单号来源字段（账单侧）
        // 计提侧字段：从外层传入，如果未传入则使用 mappingFields 的第一个字段作为默认值
        if (accrualField == null && billNoResult != null && CollUtil.isNotEmpty(billNoResult.getMappingFields())) {
            accrualField = billNoResult.getMappingFields().get(0);
        }
        v.setReconBillNoAccrualField(accrualField); // 对账单号来源字段（计提侧）
        v.setItem(hasAccrual ? accrualFirst(accrual.getItemCode(), itemCode) : itemCode); // item：优先计提，其次从context获取
        // 海外仓SKU：账单视角优先账单，其次计提
        v.setOverseasSku(StringUtils.defaultIfBlank(bill.getOverseasSku(), hasAccrual ? accrual.getOverseasSku() : null)); // 海外仓SKU
        v.setOverseasSkuBill(bill != null ? bill.getOverseasSku() : null); // 海外仓SKU（账单）
        v.setOverseasSkuAccrual(hasAccrual ? accrual.getOverseasSku() : null); // 海外仓SKU（计提）
        // 费用类型信息：优先从费用映射表获取，其次从计提明细获取
        v.setFeeCategory(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.feeTypeLevel1 : null,
                hasAccrual ? accrual.getFeeTypeLevel1() : null)); // 费用大类
        v.setFeeSubCategory(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.feeTypeLevel2 : null,
                hasAccrual ? accrual.getFeeTypeLevel2() : null)); // 费用中类
        v.setFeeDimension(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.feeDimension : null,
                hasAccrual ? accrual.getFeeDimension() : null)); // 计提最小维度
        // 倍思奇费项编码：优先从上下文获取，其次从计提明细获取（feeDimension本身就是编码）
        v.setBsqFeeLevel1Code(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.bsqFeeLevel1Code : null,
                null)); // 倍思奇1级费项编码
        v.setBsqFeeLevel2Code(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.bsqFeeLevel2Code : null,
                null)); // 倍思奇2级费项编码
        v.setBsqFeeLevel3Code(StringUtils.defaultIfBlank(
                billRecordContext != null ? billRecordContext.bsqFeeLevel3Code : null,
                hasAccrual ? accrual.getFeeDimension() : null)); // 倍思奇3级费项编码（feeDimension本身就是编码）
        v.setCarrier(hasAccrual ? accrual.getCarrier() : null); // 物流承运商
        v.setPlatformOrderNo(bill.getPlatformOrderId()); // 平台订单号
        v.setOutboundOrderNo(bill.getOutboundOrderId()); // 出库单号
        v.setReferenceOrderNo(bill.getReferenceOrderId());    // 参考单号
        v.setOverseasOrderNo(bill.getOverseasWarehouseOrderId()); // 海外仓单号
        v.setIsaNo(bill.getIsaProductStatus()); // ISA
        v.setTrackingNo(bill.getTrackingNumber()); // 跟踪号
        v.setArnNo(null); // TODO ARN 号：暂未提供来源，需要确认数据来源
        v.setStatus("SUCCESS"); // 当前仅落成功记录
        v.setArchiveStatus(0); // 初始为未归档
        v.setProcessToken(null); // TODO 对账触发批次标识/幂等键：当前未设置，需要确认是否需要从message中获取
        v.setBillCurrency(bill.getCurrency());
        v.setAccrualCurrency(hasAccrual ? accrual.getCurrency() : null);
        // 统一展示币种：优先账单币种，其次计提币种
        v.setCurrency(StringUtils.defaultIfBlank(bill.getCurrency(), hasAccrual ? accrual.getCurrency() : null));
        v.setZoneAccrual(hasAccrual ? accrual.getZoneCode() : null); // 分区-计提
        v.setZoneBill(bill.getRecipientZone()); // 分区-账单
        v.setOrderTime(bill.getOrderTime());
        v.setEstimatedPickupTime(bill.getEstimatedPickupTime());
        v.setShippingTime(bill.getShippingTime());
        v.setOverseasOutboundTime(overseasOutboundTime);
        // TODO 签收时间：当前使用海外仓出库时间，需要确认是否有专门的签收时间字段来源
        v.setReceiptTime(overseasOutboundTime);
        v.setStorageDays(bill.getTempStorageDays() != null ? bill.getTempStorageDays().intValue() : 0);
        v.setSalesChannel(hasAccrual ? accrual.getChannel() : null); // 销售渠道
        v.setCustomerReturnOrderId(bill.getCustomerReturnOrderId());
        v.setDimensions(dimensions); // 尺寸文本
        v.setThreeSideSumCm(bill != null ? bill.getThreeSideSumCm() : null); // 三边和
        v.setSpecification(bill != null ? bill.getSpecification() : null); // 规格
        v.setChargeableWeight(bill.getChargeableWeightKg()); // 计费重
        v.setRecipientCountry(recipientCountry); // 收件国家
        v.setChannel(bill.getChannelName()); // 渠道
        v.setPayCompany(resolvedPayCompany); // 付款公司
        v.setBizTypeLevel1(hasAccrual ? accrual.getBizTypeLevel1() : null);
        v.setBizTypeLevel2(hasAccrual ? accrual.getBizTypeLevel2() : null);
        v.setBizTypeLevel3(hasAccrual ? accrual.getBizTypeLevel3() : null);
        v.setTransportMode(hasAccrual ? accrual.getTransportMode() : null);
        v.setTransportChannel(hasAccrual ? accrual.getTransportChannel() : null);
        // 柜型：账单视角优先账单，其次计提
        v.setContainerType(StringUtils.defaultIfBlank(bill != null ? bill.getContainerType() : null, hasAccrual ? accrual.getContainerType() : null));
        v.setContainerTypeBill(bill != null ? bill.getContainerType() : null); // 柜型（账单）
        v.setContainerTypeAccrual(hasAccrual ? accrual.getContainerType() : null); // 柜型（计提）
        if (baseSystemGoods != null) {
            v.setProductLine(baseSystemGoods.getProductLine());
            v.setCategoryLevel1(baseSystemGoods.getBigType());
            v.setCategoryLevel3(baseSystemGoods.getSmallType());
            v.setModel(baseSystemGoods.getOldSku());
        } else {
            v.setProductLine(null);
            v.setCategoryLevel1(null);
            v.setCategoryLevel3(null);
            v.setModel(null);
        }
        v.setOrderQuantity(hasAccrual && accrual.getOrderQuantity() != null ? BigDecimal.valueOf(accrual.getOrderQuantity()) : null); // 订单数量
        v.setShopCode(hasAccrual ? accrual.getShopCode() : null); // 店铺编码
        if (baseChannelShop != null) {
            v.setShopName(baseChannelShop.getShopName());
            v.setShopEntity(baseChannelShop.getRegisteredCompany());
        } else {
            v.setShopName(null);
            v.setShopEntity(null);
        }
        v.setKeyBusinessCode(hasAccrual ? accrual.getSystemOutboundNo() : null);
        v.setStorageAgeDays(bill != null ? bill.getStorageAgeDays() : null); // 库龄：来自账单宽表
        v.setInventoryAgeBucket(hasAccrual ? accrual.getRentAgeBucket() : null); // 库龄段：来自计提表
        v.setDiffFlag(diffFlag);
        v.setUserTagged(0); // 默认系统打标
        v.setNote(null); // 备注留痕，默认空
        v.setId(null);
        v.setCreatedTime(null);
        v.setCreatedBy(null);
        v.setUpdatedTime(null);
        v.setUpdatedBy(null);
        v.setIsDeleted(0);

        // ===== 3. 差异对比. 数量 / 箱数 / SKU / 尺寸 / 体积 / 重量 / 单价 / 金额 / 币种 =====
        BigDecimal qtyBill = bill.getPieceCount() != null ? BigDecimal.valueOf(bill.getPieceCount()) : null;
        BigDecimal qtyAccrual = hasAccrual && accrual.getQuantity() != null ? BigDecimal.valueOf(accrual.getQuantity()) : null;
        v.setQtyBill(qtyBill);
        v.setQtyAccrual(qtyAccrual);
        v.setQtyDiff(calcDiff(qtyBill, qtyAccrual));

        BigDecimal boxBill = bill.getBoxCount() != null ? BigDecimal.valueOf(bill.getBoxCount()) : null;
        BigDecimal boxAccrual = hasAccrual && accrual.getBoxCount() != null ? BigDecimal.valueOf(accrual.getBoxCount()) : null;
        v.setBoxBill(boxBill);
        v.setBoxAccrual(boxAccrual);
        v.setBoxDiff(calcDiff(boxBill, boxAccrual));

        BigDecimal palletCountBill = bill != null && bill.getPalletCount() != null ? BigDecimal.valueOf(bill.getPalletCount()) : null;
        BigDecimal palletCountAccrual = hasAccrual && accrual.getPalletCount() != null ? BigDecimal.valueOf(accrual.getPalletCount()) : null;
        v.setPalletCountBill(palletCountBill);
        v.setPalletCountAccrual(palletCountAccrual);
        v.setLabelCount(bill != null ? bill.getLabelCount() : null); // 贴标数

        BigDecimal skuBill = bill.getSkuQuantity() != null ? BigDecimal.valueOf(bill.getSkuQuantity()) : null;
        Long productLabel = hasAccrual ? safeToLong(accrual.getProductLabel()) : null;
        BigDecimal skuAccrual = productLabel != null ? BigDecimal.valueOf(productLabel) : null;
        v.setSkuBill(skuBill);
        v.setSkuAccrual(skuAccrual);
        v.setSkuDiff(calcDiff(skuBill, skuAccrual));

        BigDecimal lengthBill = null;
        BigDecimal widthBill = null;
        BigDecimal heightBill = null;
        BigDecimal lengthAccrual = null;
        BigDecimal widthAccrual = null;
        BigDecimal heightAccrual = null;
        String unitType = null;
        if (bill.getLengthCm() != null || bill.getWidthCm() != null || bill.getHeightCm() != null) {
            unitType = UnitType.CM;
            lengthBill = bill.getLengthCm();
            widthBill = bill.getWidthCm();
            heightBill = bill.getHeightCm();

            // 计提的长宽高：只有当hasAccrual为true时，才从baseSystemGoods获取
            lengthAccrual = hasAccrual && baseSystemGoods != null ? baseSystemGoods.getInnerBoxLong() : null;
            widthAccrual = hasAccrual && baseSystemGoods != null ? baseSystemGoods.getInnerBoxWide() : null;
            heightAccrual = hasAccrual && baseSystemGoods != null ? baseSystemGoods.getInnerBoxHeight() : null;

        } else {
            unitType = UnitType.INCH;
            lengthBill = bill.getLengthIn();
            widthBill = bill.getWidthIn();
            heightBill = bill.getHeightIn();
            // 计提的长宽高：只有当hasAccrual为true时，才从baseSystemGoods获取
            lengthAccrual = hasAccrual && baseSystemGoods != null ? baseSystemGoods.getInnerBoxLongInch() : null;
            widthAccrual = hasAccrual && baseSystemGoods != null ? baseSystemGoods.getInnerBoxWideInch() : null;
            heightAccrual = hasAccrual && baseSystemGoods != null ? baseSystemGoods.getInnerBoxHeightInch() : null;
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
        String volumeUnitType = getVolumeUnit(bill);
        BigDecimal volumeBill = getVolumeBill(bill);
        BigDecimal volumeAccrual = null;
        // 计提的体积：只有当hasAccrual为true时，才从accrual获取
        if (hasAccrual && accrual.getVolumeCbm() != null) {
            volumeAccrual = accrual.getVolumeCbm();
            if (volumeUnitType != null && UnitType.INCH3.equals(volumeUnitType)) {
                volumeAccrual = convertVolumeToM3(volumeAccrual, volumeUnitType);
            }
        }
        v.setVolumeBill(volumeBill);
        v.setVolumeAccrual(volumeAccrual);
        v.setVolumeDiff(calcDiff(volumeBill, volumeAccrual));
        v.setVolumeUnitType(volumeUnitType);

        // 重量差异（根据账单单位选择，优先kg，否则lbs）
        String weightUnitType = getWeightUnit(bill);
        BigDecimal weightBill = getWeightBill(bill);
        BigDecimal weightAccrual = null;
        // 计提的重量：只有当hasAccrual为true时，才从baseSystemGoods获取
        if (hasAccrual) {
            if (UnitType.KG.equals(weightUnitType)) {
                weightAccrual = baseSystemGoods != null && baseSystemGoods.getWeight() != null ? baseSystemGoods.getWeight() : null;
            } else if (UnitType.LBS.equals(weightUnitType)) {
                weightAccrual = baseSystemGoods != null && baseSystemGoods.getInnerBoxGrossWeightLbs() != null ? baseSystemGoods.getInnerBoxGrossWeightLbs() : null;
            }
        }
        v.setWeightBill(weightBill);
        v.setWeightAccrual(weightAccrual);
        v.setWeightUnitType(weightUnitType);
        v.setWeightDiff(calcDiff(weightBill, weightAccrual));

        BigDecimal unitPriceBill = bill.getUnitPrice();
        BigDecimal unitPriceAccrual = hasAccrual ? accrual.getUnitPrice() : null;
        v.setUnitPriceBill(unitPriceBill);
        v.setUnitPriceAccrual(unitPriceAccrual);
        v.setUnitPriceDiff(calcDiff(unitPriceBill, unitPriceAccrual));

        BigDecimal amountBill = safeToBigDecimal(bill != null ? bill.getAmount() : null);
        BigDecimal amountAccrual = hasAccrual ? safeToBigDecimal(accrual.getAmount()) : null;
        v.setAmountBill(amountBill);
        v.setAmountAccrual(amountAccrual);
        v.setAmountDiff(calcDiff(amountBill, amountAccrual));

        BigDecimal fuelBill = safeToBigDecimal(bill != null ? bill.getFuelSurcharge() : null);
        BigDecimal fuelAccrual = null; // TODO 计提燃油费率字段待落地
        v.setFuelBill(fuelBill);
        v.setFuelAccrual(fuelAccrual);
        return v;
    }
}

