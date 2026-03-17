package org.bsq.tms.fee.modules.accrual.core.router;

import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.accrual.domain.dto.StandardizedRecord;
import org.bsq.tms.fee.modules.accrual.enums.BusinessTypeEnum;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 业务类型路由器
 * 根据 business_type、channel_code、vc_type 等字段识别二级业务类型
 * 
 * <p>支持的出库业务类型（9种）：
 * <ul>
 *   <li>OUT_O2O - 海外仓转海外仓</li>
 *   <li>OUT_O2P - 海外仓转平台仓</li>
 *   <li>VCPO - VC-PO履约</li>
 *   <li>WMT1P - 沃尔玛1P</li>
 *   <li>OUT_SALES_2B - 2B贸易出库单</li>
 *   <li>VC-DF - VC-DF履约</li>
 *   <li>OUT_SALES - 一件代发</li>
 *   <li>OUT_REISSUE - 客服补发</li>
 *   <li>OUT_SCRAP - 仓内报废</li>
 * </ul>
 * 
 * <p>支持的入库业务类型（4种）：
 * <ul>
 *   <li>IN_D2O - 国内发海外仓</li>
 *   <li>IN_S2O - 供应商发海外仓</li>
 *   <li>IN_O2O - 海外仓转海外仓</li>
 *   <li>IN_RETURN - 退件入库</li>
 * </ul>
 */
@Slf4j
@Component
public class BusinessTypeRouter {

    /**
     * 从标准化记录中确定业务类型
     * 从 StandardizedRecord 中提取 businessType、channelCode、vcType，然后调用 route 方法
     *
     * @param record 标准化记录
     * @return 业务类型枚举，如果无法识别则返回 null 或 OTHER
     */
    public BusinessTypeEnum determineBusinessType(StandardizedRecord record) {
        if (record == null) {
            log.warn("标准化记录为空，无法确定业务类型");
            return BusinessTypeEnum.OTHER;
        }

        String businessType = record.getBusinessType();
        String channelCode = record.getChannelCode();
        String vcType = record.getVcType();
        String isDeliveryByEc = record.getIsDeliveryByEc();

        log.debug("从标准化记录确定业务类型: businessType={}, channelCode={}, vcType={}", 
                businessType, channelCode, vcType);

        BusinessTypeEnum result = route(businessType, channelCode, vcType, isDeliveryByEc);
        
        if (result == null) {
            log.warn("无法从标准化记录确定业务类型，返回OTHER: businessType={}, channelCode={}, vcType={}", 
                    businessType, channelCode, vcType);
            return BusinessTypeEnum.OTHER;
        }

        return result;
    }

    /**
     * 路由到具体的业务类型
     * 根据 business_type、channel_code、vc_type 识别二级业务类型
     *
     * @param businessType 业务类型
     * @param channelCode  渠道代码
     * @param vcType       VC类型
     * @return 业务类型枚举
     */
    public BusinessTypeEnum route(String businessType, String channelCode, String vcType, String isEcang) {
        log.debug("业务类型路由: businessType={}, channelCode={}, vcType={}", 
                businessType, channelCode, vcType);

        if (!StringUtils.hasText(businessType)) {
            log.warn("业务类型为空，无法路由");
            return null;
        }

        String type = businessType.toUpperCase();

        // 判断是出库还是入库
        if (type.startsWith("OUT_")) {
            return routeOutboundBusinessType(type, channelCode, vcType, isEcang);
        } else if (type.startsWith("IN_")) {
            return routeInboundBusinessType(type, channelCode, vcType);
        } else {
            log.warn("未识别的业务类型前缀: {}", businessType);
            return null;
        }
    }

    /**
     * 路由出库业务类型
     * 根据流程图的判断逻辑识别9种出库业务类型
     *
     * @param businessType 业务类型（已转大写）
     * @param channelCode  渠道代码
     * @param vcType       VC类型
     * @return 出库业务类型枚举
     */
    private BusinessTypeEnum routeOutboundBusinessType(String businessType, String channelCode, String vcType, String isEcang) {
        String channel = channelCode != null ? channelCode.toUpperCase() : "";
        String vc = vcType != null ? vcType.toUpperCase() : "";

        // 1. 仓内报废 (OUT_SCRAP)
        if (businessType.contains("OUT_SCRAP") || businessType.contains("SCRAP")) {
            log.debug("识别为仓内报废: OUT_SCRAP");
            return BusinessTypeEnum.OUT_SCRAP;
        }

        // 2. 客服补发 (OUT_REISSUE)
        if (businessType.contains("OUT_REISSUE") || businessType.contains("REISSUE")) {
            log.debug("识别为客服补发: OUT_REISSUE");
            return BusinessTypeEnum.OUT_REISSUE;
        }

        // 3. 海外仓转海外仓 (OUT_O2O)
        if (businessType.equals("OUT_O2O") || businessType.contains("O2O")) {
            log.debug("识别为海外仓转海外仓: OUT_O2O");
            return BusinessTypeEnum.OUT_O2O;
        }

        // 4. 海外仓转平台仓 (OUT_O2P)
        if (businessType.equals("OUT_O2P") || businessType.contains("O2P")) {
            log.debug("识别为海外仓转平台仓: OUT_O2P");
            return BusinessTypeEnum.OUT_O2P;
        }

        // 5. 判断 OUT_SALES 相关业务类型
        if (businessType.equals("OUT_SALES")) {
            // 5.1 VCPO: business_type=OUT_SALES && channel_code=AMZVC && vc_type=COLLECT/PREPAID
            if (channel.contains("AMZVC")) {
                if (vc.contains("COLLECT") || vc.contains("PREPAID")) {
                    log.debug("识别为VC-PO履约: VCPO");
                    return BusinessTypeEnum.OUT_VCPO;
                }
                // 5.2 VC-DF: business_type=OUT_SALES && channel_code=AMZVC && vc_type=DF
                else if (vc.contains("DF")) {
                    log.debug("识别为VC-DF履约: VC_DF");
                    return BusinessTypeEnum.OUT_VC_DF;
                }
            }
            // 5.3 一件代发: business_type=OUT_SALES && channel_code not in (AMZVC, WMT1P)
            else if (!channel.contains("WMT1P")) {
                log.debug("识别为一件代发: OUT_SALES");
                return BusinessTypeEnum.OUT_SALES_1D;
            }
        }

        // 6. 判断 OUT_SALES_2B 相关业务类型
        if (businessType.contains("OUT_SALES_2B")) {
            // 6.1 WMT1P: business_type=OUT_SALES_2B && channel_code=WMT1P
            if (channel.contains("WMT1P")) {
                log.debug("识别为沃尔玛1P: WMT1P");
                return BusinessTypeEnum.OUT_WMT1P;
            }
            // 6.2 一件代发: business_type=OUT_SALES_2B && channel_code!=WMT1P
            else if (!channel.contains("WMT1P") && isEcang.contains("是")) {
                log.debug("识别为一件代发（2B渠道）: OUT_SALES");
                return BusinessTypeEnum.OUT_SALES_2B_EC;
            }
            // 6.3 2B贸易出库单: business_type=OUT_SALES_2B && channel_code not in (AMZVC, WMT1P)
            else if (!channel.contains("WMT1P") && isEcang.contains("否")) {
                log.debug("识别为2B贸易出库单: OUT_SALES_2B");
                return BusinessTypeEnum.OUT_SALES_2B;
            }
        }

        // 默认返回 null，表示未识别
        log.warn("未能识别的出库业务类型: businessType={}, channelCode={}, vcType={}", 
                businessType, channelCode, vcType);
        return null;
    }

    /**
     * 路由入库业务类型
     * 根据流程图的判断逻辑识别4种入库业务类型
     *
     * @param businessType 业务类型（已转大写）
     * @param channelCode  渠道代码（暂未使用）
     * @param vcType       VC类型（暂未使用）
     * @return 入库业务类型枚举
     */
    private BusinessTypeEnum routeInboundBusinessType(String businessType, String channelCode, String vcType) {
        // 1. 国内发海外仓 (IN_D2O)
        if (businessType.contains("IN_D2O") || businessType.contains("D2O")) {
            log.debug("识别为国内发海外仓: IN_D2O");
            return BusinessTypeEnum.IN_D2O;
        }

        // 2. 供应商发海外仓 (IN_S2O)
        if (businessType.contains("IN_S2O") || businessType.contains("S2O")) {
            log.debug("识别为供应商发海外仓: IN_S2O");
            return BusinessTypeEnum.IN_D2O;
        }

        // 3. 海外仓转海外仓 (IN_O2O)
        if (businessType.contains("IN_O2O") || businessType.contains("O2O")) {
            log.debug("识别为海外仓转海外仓: IN_O2O");
            return BusinessTypeEnum.IN_O2O;
        }

        // 4. 退件入库 (IN_RETURN)
        if (businessType.contains("IN_RETURN") || businessType.contains("RETURN")) {
            log.debug("识别为退件入库: IN_RETURN");
            return BusinessTypeEnum.IN_RETURN;
        }

        // 默认返回 null，表示未识别
        log.warn("未能识别的入库业务类型: businessType={}", businessType);
        return null;
    }

    /**
     * 判断是否为出库业务
     *
     * @param businessType 业务类型
     * @return true-出库，false-入库或其他
     */
    public boolean isOutbound(String businessType) {
        if (!StringUtils.hasText(businessType)) {
            return false;
        }
        return businessType.toUpperCase().startsWith("OUT_");
    }

    /**
     * 判断是否为入库业务
     *
     * @param businessType 业务类型
     * @return true-入库，false-出库或其他
     */
    public boolean isInbound(String businessType) {
        if (!StringUtils.hasText(businessType)) {
            return false;
        }
        return businessType.toUpperCase().startsWith("IN_");
    }

    /**
     * 判断是否需要易仓履约
     * 根据流程图，以下业务类型需要走易仓履约分支：
     * - VCPO、VC-DF、一件代发、客服补发（如果是易仓履约）
     * - 2B贸易出库单（如果是易仓履约）
     *
     * @param businessTypeEnum 业务类型枚举
     * @return true-需要易仓履约，false-不需要
     */
    public boolean needsEcangFulfillment(BusinessTypeEnum businessTypeEnum) {
        if (businessTypeEnum == null) {
            return false;
        }

        switch (businessTypeEnum) {
            case OUT_VCPO:
            case OUT_VC_DF:
            case OUT_SALES:
            case OUT_REISSUE:
            case OUT_SALES_2B:
                // 这些业务类型可能需要易仓履约，但需要结合实际的 is_delivery_by_ec 字段判断
                return true;
            default:
                return false;
        }
    }

    /**
     * 判断业务类型是否需要处理出库费
     *
     * @param businessType 业务类型枚举
     * @return true-需要处理出库费，false-不需要
     */
    public boolean needsOutboundFee(BusinessTypeEnum businessType) {
        if (businessType == null) {
            return false;
        }

        // 所有OUT_开头的业务类型都需要处理出库费
        return businessType == BusinessTypeEnum.OUT_O2O ||
               businessType == BusinessTypeEnum.OUT_O2P ||
               businessType == BusinessTypeEnum.OUT_VCPO ||
               businessType == BusinessTypeEnum.OUT_WMT1P ||
               businessType == BusinessTypeEnum.OUT_SALES_2B ||
               businessType == BusinessTypeEnum.OUT_VC_DF ||
               businessType == BusinessTypeEnum.OUT_SALES ||
               businessType == BusinessTypeEnum.OUT_REISSUE ||
               businessType == BusinessTypeEnum.OUT_SCRAP;
    }

    /**
     * 判断业务类型是否需要处理入库费
     *
     * @param businessType 业务类型枚举
     * @return true-需要处理入库费，false-不需要
     */
    public boolean needsInboundFee(BusinessTypeEnum businessType) {
        if (businessType == null) {
            return false;
        }

        // 所有IN_开头的业务类型都需要处理入库费
        return businessType == BusinessTypeEnum.IN_D2O ||
               businessType == BusinessTypeEnum.IN_S2O ||
               businessType == BusinessTypeEnum.IN_O2O ||
               businessType == BusinessTypeEnum.IN_RETURN;
    }
}
