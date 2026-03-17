package org.bsq.tms.fee.modules.ecang.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 物流试算响应DTO
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
@Data
public class LogisticsTrialResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 响应码
     */
    private Integer code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 价格方案列表
     */
    private List<PriceResultDTO> result;

    /**
     * 时间戳
     */
    private Long timestamp;

    /**
     * 价格方案DTO
     */
    @Data
    public static class PriceResultDTO implements Serializable {
        
        private static final long serialVersionUID = 1L;

        private String ruleId;

        private String ruleName;

        /**
         * 产品代码
         */
        private String productCode;

        /**
         * 产品名称
         */
        private String productName;

        /**
         * 产品名称（第二语言）
         */
        private String productNameLang2;

        /**
         * 货币代码
         */
        private String currencyCode;

        /**
         * 总价（原币种）
         */
        private Double totalPrice;

        /**
         * 总价（人民币）
         */
        private Double totalRmbPrice;

        /**
         * 计费重量
         */
        private Double chargedWeight;

        /**
         * 重量尺寸单位
         */
        private Integer weightSizeUnit;

        /**
         * 时效/生效时间
         */
        private String effectiveTime;

        /**
         * 收入分区名称
         */
        private String incomeZdName;

        /**
         * 是否偏远地区
         */
        private Boolean remoteFlag;

        /**
         * 是否存在费用偏差
         */
        private Boolean feeDeviation;

        /**
         * 费用明细列表
         */
        private List<FeeItemDTO> feeList;
    }

    /**
     * 费用明细DTO
     */
    @Data
    public static class FeeItemDTO implements Serializable {
        
        private static final long serialVersionUID = 1L;

        /**
         * 费用类型代码
         */
        private String expenseType;

        /**
         * 费用类型文本
         */
        private String expenseType_dictText;

        /**
         * 费用金额（原币种）
         */
        private Double expenseAmount;

        /**
         * 人民币金额
         */
        private Double rmbAmount;

        private Double unitPrice;

        /**
         * 货币代码
         */
        private String currencyCode;

        /**
         * 汇率
         */
        private Double currencyRate;
    }
}

