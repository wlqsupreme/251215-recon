package org.bsq.tms.fee.modules.accrual.core.calculate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.bsq.tms.fee.modules.accrual.enums.FeeTypeEnum;
import org.bsq.tms.fee.modules.accrual.domain.entity.FeeAccrualFeeMapping;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 业务类型映射服务
 * 根据warehouse_order的业务类型等字段映射到具体的费用项
 * 
 * <p>核心功能：
 * <ul>
 *   <li>根据business_type、channel_code、vc_type等字段确定业务场景</li>
 *   <li>映射到FeeAccrualFeeMapping中的具体费用项</li>
 *   <li>支持出入库、仓租、增值服务等多种费用类型</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BusinessTypeMappingService {

    private final IFeeMappingService feeMappingService;

    /**
     * 根据业务类型映射费用项
     *
     * @param rawData 原始单据数据
     * @return 匹配的费用项列表
     */
    public List<FeeAccrualFeeMapping> mapBusinessTypeToFeeItems(Map<String, Object> rawData) {
        log.debug("开始业务类型映射: {}", rawData);

        List<FeeAccrualFeeMapping> mappedFeeItems = new ArrayList<>();

        try {
            // 1. 提取关键字段
            String businessType = getString(rawData, "business_type");
            String channelCode = getString(rawData, "channel_code");
            String vcType = getString(rawData, "vc_type");
            String isDeliveryByEc = getString(rawData, "is_delivery_by_ec");
            String warehouseCode = getString(rawData, "warehouse_code");

            if (!StringUtils.hasText(businessType)) {
                log.warn("业务类型为空，跳过映射: {}", rawData);
                return mappedFeeItems;
            }

            // 2. 判断费用大类
            FeeTypeEnum feeType = determineFeeType(businessType);
            log.debug("确定费用大类: businessType={}, feeType={}", businessType, feeType);

            // 3. 根据费用大类进行具体映射
            switch (feeType) {
                case OUTBOUND:
                    mappedFeeItems = mapOutboundFeeItems(businessType, channelCode, vcType, isDeliveryByEc, warehouseCode);
                    break;
                case INBOUND:
                    mappedFeeItems = mapInboundFeeItems(businessType, warehouseCode);
                    break;
                case STORAGE_RENT:
                    mappedFeeItems = mapStorageRentFeeItems(warehouseCode);
                    break;
                case VALUE_ADDED_SERVICE:
                    mappedFeeItems = mapValueAddedServiceFeeItems(warehouseCode);
                    break;
                default:
                    log.warn("未识别的费用类型: businessType={}", businessType);
                    break;
            }

            log.info("业务类型映射完成: businessType={}, 映射费用项数量={}", businessType, mappedFeeItems.size());

        } catch (Exception e) {
            log.error("业务类型映射失败: rawData={}", rawData, e);
        }

        return mappedFeeItems;
    }

    /**
     * 确定费用大类
     *
     * @param businessType 业务类型
     * @return 费用大类枚举
     */
    private FeeTypeEnum determineFeeType(String businessType) {
        if (businessType.startsWith("OUT_")) {
            return FeeTypeEnum.OUTBOUND;
        } else if (businessType.startsWith("IN_")) {
            return FeeTypeEnum.INBOUND;
        } else if (businessType.contains("RENT") || businessType.contains("STORAGE")) {
            return FeeTypeEnum.STORAGE_RENT;
        } else if (businessType.contains("SERVICE") || businessType.contains("VALUE")) {
            return FeeTypeEnum.VALUE_ADDED_SERVICE;
        } else {
            return FeeTypeEnum.OTHER;
        }
    }

    /**
     * 映射出库费用项
     *
     * @param businessType    业务类型
     * @param channelCode     渠道代码
     * @param vcType          VC类型
     * @param isDeliveryByEc  是否易仓履约
     * @param warehouseCode   仓库代码
     * @return 出库费用项列表
     */
    private List<FeeAccrualFeeMapping> mapOutboundFeeItems(String businessType, String channelCode, 
                                                           String vcType, String isDeliveryByEc, String warehouseCode) {
        List<FeeAccrualFeeMapping> feeItems = new ArrayList<>();

        // 根据流程图判断具体的出库业务类型
        BusinessTypeEnum outboundBusinessType = determineOutboundBusinessType(businessType, channelCode, vcType);
        
        log.debug("确定出库业务类型: {}", outboundBusinessType);

        switch (outboundBusinessType) {
            case OUT_O2O: // 海外仓转海外仓
                feeItems.addAll(queryFeeItems("OUT_O2O", "库内费", warehouseCode));
                feeItems.addAll(queryFeeItems("OUT_O2O", "尾程费", warehouseCode));
                break;

            case OUT_O2P: // 海外仓转平台仓
                feeItems.addAll(queryFeeItems("OUT_O2P", "库内费", warehouseCode));
                feeItems.addAll(queryFeeItems("OUT_O2P", "尾程费", warehouseCode));
                break;

            case OUT_VCPO: // VCPO
                if ("是".equals(isDeliveryByEc)) {
                    // 易仓履约：查询易仓订单费用数据
                    feeItems.addAll(queryFeeItems("OUT_VCPO_EC", "易仓履约费", warehouseCode));
                } else {
                    // 非易仓履约：走价卡计算
                    feeItems.addAll(queryFeeItems("OUT_VCPO", "库内费", warehouseCode));
                    feeItems.addAll(queryFeeItems("OUT_VCPO", "尾程费", warehouseCode));
                }
                break;

            case OUT_WMT1P: // WMT1P
                feeItems.addAll(queryFeeItems("OUT_WMT1P", "库内费", warehouseCode));
                feeItems.addAll(queryFeeItems("OUT_WMT1P", "尾程费", warehouseCode));
                break;

            case OUT_SALES_2B: // 2B贸易出库单
                if ("是".equals(isDeliveryByEc)) {
                    feeItems.addAll(queryFeeItems("OUT_SALES_2B_EC", "易仓履约费", warehouseCode));
                } else {
                    feeItems.addAll(queryFeeItems("OUT_SALES_2B", "库内费", warehouseCode));
                    feeItems.addAll(queryFeeItems("OUT_SALES_2B", "尾程费", warehouseCode));
                }
                break;

            case OUT_VC_DF: // VC-DF
                feeItems.addAll(queryFeeItems("OUT_VC_DF_EC", "易仓履约费", warehouseCode));
                break;

            case OUT_SALES_1D: // 一件代发
                feeItems.addAll(queryFeeItems("OUT_SALES_1D_EC", "易仓履约费", warehouseCode));
                break;

            case OUT_REISSUE: // 客服补发
                feeItems.addAll(queryFeeItems("OUT_REISSUE_EC", "易仓履约费", warehouseCode));
                break;

            case OUT_SCRAP: // 仓内报废
                feeItems.addAll(queryFeeItems("OUT_SCRAP", "库内费", warehouseCode));
                break;

            default:
                log.warn("未识别的出库业务类型: {}", outboundBusinessType);
                break;
        }

        return feeItems;
    }

    /**
     * 确定出库业务类型
     *
     * @param businessType 业务类型
     * @param channelCode  渠道代码
     * @param vcType       VC类型
     * @return 出库业务类型枚举
     */
    private BusinessTypeEnum determineOutboundBusinessType(String businessType, String channelCode, String vcType) {
        // 根据流程图逻辑判断
        if ("OUT_O2O".equals(businessType)) {
            return BusinessTypeEnum.OUT_O2O;
        } else if ("OUT_O2P".equals(businessType)) {
            return BusinessTypeEnum.OUT_O2P;
        } else if ("OUT_SALES".equals(businessType) && "AMZVC".equals(channelCode)) {
            if ("COLLECT".equals(vcType) || "PREPAID".equals(vcType)) {
                return BusinessTypeEnum.OUT_VCPO;
            } else if ("DF".equals(vcType)) {
                return BusinessTypeEnum.OUT_VC_DF;
            }
        } else if ("OUT_SALES_2B".equals(businessType) && "WMT1P".equals(channelCode)) {
            return BusinessTypeEnum.OUT_WMT1P;
        } else if ("OUT_SALES_2B".equals(businessType) && !"AMZVC".equals(channelCode) && !"WMT1P".equals(channelCode)) {
            return BusinessTypeEnum.OUT_SALES_2B;
        } else if ("OUT_SALES".equals(businessType) && !"AMZVC".equals(channelCode) && !"WMT1P".equals(channelCode)) {
            return BusinessTypeEnum.OUT_SALES_1D;
        } else if ("OUT_REISSUE".equals(businessType)) {
            return BusinessTypeEnum.OUT_REISSUE;
        } else if ("OUT_SCRAP".equals(businessType)) {
            return BusinessTypeEnum.OUT_SCRAP;
        }

        return BusinessTypeEnum.OTHER;
    }

    /**
     * 映射入库费用项
     *
     * @param businessType  业务类型
     * @param warehouseCode 仓库代码
     * @return 入库费用项列表
     */
    private List<FeeAccrualFeeMapping> mapInboundFeeItems(String businessType, String warehouseCode) {
        List<FeeAccrualFeeMapping> feeItems = new ArrayList<>();

        // 根据流程图，所有入库类型都是库内费
        switch (businessType) {
            case "IN_D2O": // 国内发海外仓
                feeItems.addAll(queryFeeItems("IN_D2O", "库内费", warehouseCode));
                break;
            case "IN_S2O": // 供应商发海外仓
                feeItems.addAll(queryFeeItems("IN_S2O", "库内费", warehouseCode));
                break;
            case "IN_O2O": // 海外仓转海外仓
                feeItems.addAll(queryFeeItems("IN_O2O", "库内费", warehouseCode));
                break;
            case "IN_RETURN": // 退件入库
                feeItems.addAll(queryFeeItems("IN_RETURN", "库内费", warehouseCode));
                break;
            default:
                log.warn("未识别的入库业务类型: {}", businessType);
                break;
        }

        return feeItems;
    }

    /**
     * 映射仓租费用项
     *
     * @param warehouseCode 仓库代码
     * @return 仓租费用项列表
     */
    private List<FeeAccrualFeeMapping> mapStorageRentFeeItems(String warehouseCode) {
        return queryFeeItems("STORAGE_RENT", "仓租费", warehouseCode);
    }

    /**
     * 映射增值服务费用项
     *
     * @param warehouseCode 仓库代码
     * @return 增值服务费用项列表
     */
    private List<FeeAccrualFeeMapping> mapValueAddedServiceFeeItems(String warehouseCode) {
        return queryFeeItems("VALUE_ADDED", "增值服务费", warehouseCode);
    }

    /**
     * 查询费用项
     *
     * @param businessType  业务类型
     * @param feeCategory   费用分类
     * @param warehouseCode 仓库代码
     * @return 费用项列表
     */
    private List<FeeAccrualFeeMapping> queryFeeItems(String businessType, String feeCategory, String warehouseCode) {
        try {
            // 根据业务类型、费用分类、仓库代码查询费用映射
//            return feeMappingService.queryByBusinessTypeAndCategory(businessType, feeCategory, warehouseCode);
            return new ArrayList<>();
        } catch (Exception e) {
            log.error("查询费用项失败: businessType={}, feeCategory={}, warehouseCode={}", 
                    businessType, feeCategory, warehouseCode, e);
            return new ArrayList<>();
        }
    }

    /**
     * 从Map中获取字符串值
     *
     * @param data 数据Map
     * @param key  键名
     * @return 字符串值
     */
    private String getString(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value != null ? value.toString() : null;
    }
}
