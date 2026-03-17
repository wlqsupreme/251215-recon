package org.bsq.tms.fee.modules.accrual.core.classifier;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 运输方式分类器
 * 根据 shipping_method 判断运输方式（卡派/搬仓、快递）和是否自提
 * 
 * <p>核心功能：
 * <ul>
 *   <li>判断是否为卡派/搬仓运输</li>
 *   <li>判断是否为快递运输</li>
 *   <li>判断是否为自提方式</li>
 * </ul>
 * 
 * <p>运输方式分类规则：
 * <ul>
 *   <li>卡派/搬仓：包含 TRUCK、卡派、搬仓、FTL、LTL 等关键词</li>
 *   <li>快递：包含 EXPRESS、快递、DHL、FEDEX、UPS 等关键词</li>
 *   <li>自提：包含 PICKUP、自提、自取 等关键词</li>
 * </ul>
 */
@Slf4j
@Component
public class ShippingMethodClassifier {

    // 卡派/搬仓关键词
    private static final String[] TRUCK_KEYWORDS = {
            "TRUCK", "卡派", "搬仓", "FTL", "LTL", "整车", "零担", "TRANSFER"
    };

    // 快递关键词
    private static final String[] EXPRESS_KEYWORDS = {
            "EXPRESS", "快递", "DHL", "FEDEX", "UPS", "TNT", "EMS", 
            "USPS", "顺丰", "SF", "COURIER"
    };

    // 自提关键词
    private static final String[] PICKUP_KEYWORDS = {
            "PICKUP", "自提", "自取", "SELF_PICKUP", "COLLECT"
    };

    /**
     * 判断是否为卡派/搬仓运输
     *
     * @param shippingMethod 运输方式
     * @return true-卡派/搬仓，false-其他
     */
    public boolean isTruckDelivery(String shippingMethod) {
        if (!StringUtils.hasText(shippingMethod)) {
            return false;
        }

        String method = shippingMethod.toUpperCase();
        for (String keyword : TRUCK_KEYWORDS) {
            if (method.contains(keyword.toUpperCase())) {
                log.debug("识别为卡派/搬仓运输: shippingMethod={}, keyword={}", shippingMethod, keyword);
                return true;
            }
        }

        return false;
    }

    /**
     * 判断是否为快递运输
     *
     * @param shippingMethod 运输方式
     * @return true-快递，false-其他
     */
    public boolean isExpressDelivery(String shippingMethod) {
        if (!StringUtils.hasText(shippingMethod)) {
            return false;
        }

        String method = shippingMethod.toUpperCase();
        for (String keyword : EXPRESS_KEYWORDS) {
            if (method.contains(keyword.toUpperCase())) {
                log.debug("识别为快递运输: shippingMethod={}, keyword={}", shippingMethod, keyword);
                return true;
            }
        }

        return false;
    }

    /**
     * 判断是否为自提方式
     *
     * @param shippingMethod 运输方式
     * @return true-自提，false-非自提
     */
    public boolean isPickup(String shippingMethod) {
        if (!StringUtils.hasText(shippingMethod)) {
            return false;
        }

        String method = shippingMethod.toUpperCase();
        for (String keyword : PICKUP_KEYWORDS) {
            if (method.contains(keyword.toUpperCase())) {
                log.debug("识别为自提方式: shippingMethod={}, keyword={}", shippingMethod, keyword);
                return true;
            }
        }

        return false;
    }

    /**
     * 分类运输方式
     * 返回运输方式的分类结果
     *
     * @param shippingMethod 运输方式
     * @return 运输方式分类枚举
     */
    public ShippingMethodType classify(String shippingMethod) {
        if (!StringUtils.hasText(shippingMethod)) {
            log.debug("运输方式为空，返回 UNKNOWN");
            return ShippingMethodType.UNKNOWN;
        }

        // 优先判断自提（因为可能是"快递自提"或"卡派自提"）
        if (isPickup(shippingMethod)) {
            return ShippingMethodType.PICKUP;
        }

        // 判断卡派/搬仓
        if (isTruckDelivery(shippingMethod)) {
            return ShippingMethodType.TRUCK;
        }

        // 判断快递
        if (isExpressDelivery(shippingMethod)) {
            return ShippingMethodType.EXPRESS;
        }

        // 未识别
        log.debug("未识别的运输方式: {}", shippingMethod);
        return ShippingMethodType.UNKNOWN;
    }

    /**
     * 获取运输方式的详细分类结果
     * 包含运输类型和是否自提两个维度
     *
     * @param shippingMethod 运输方式
     * @return 运输方式详细分类结果
     */
    public ShippingMethodDetail classifyDetail(String shippingMethod) {
        ShippingMethodDetail detail = new ShippingMethodDetail();
        detail.setShippingMethod(shippingMethod);

        if (!StringUtils.hasText(shippingMethod)) {
            detail.setType(ShippingMethodType.UNKNOWN);
            detail.setPickup(false);
            return detail;
        }

        // 判断是否自提
        boolean isPickup = isPickup(shippingMethod);
        detail.setPickup(isPickup);

        // 判断运输类型（如果是自提，进一步判断是哪种运输方式的自提）
        if (isTruckDelivery(shippingMethod)) {
            detail.setType(ShippingMethodType.TRUCK);
        } else if (isExpressDelivery(shippingMethod)) {
            detail.setType(ShippingMethodType.EXPRESS);
        } else if (isPickup) {
            // 如果只能识别为自提，但无法识别具体运输方式
            detail.setType(ShippingMethodType.PICKUP);
        } else {
            detail.setType(ShippingMethodType.UNKNOWN);
        }

        log.debug("运输方式分类详情: shippingMethod={}, type={}, isPickup={}", 
                shippingMethod, detail.getType(), detail.isPickup());

        return detail;
    }

    /**
     * 运输方式类型枚举
     */
    public enum ShippingMethodType {
        TRUCK("卡派/搬仓"),
        EXPRESS("快递"),
        PICKUP("自提"),
        UNKNOWN("未知");

        private final String description;

        ShippingMethodType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 运输方式详细分类结果
     */
    public static class ShippingMethodDetail {
        private String shippingMethod;      // 原始运输方式
        private ShippingMethodType type;    // 运输类型
        private boolean pickup;             // 是否自提

        // Getters and Setters
        public String getShippingMethod() {
            return shippingMethod;
        }

        public void setShippingMethod(String shippingMethod) {
            this.shippingMethod = shippingMethod;
        }

        public ShippingMethodType getType() {
            return type;
        }

        public void setType(ShippingMethodType type) {
            this.type = type;
        }

        public boolean isPickup() {
            return pickup;
        }

        public void setPickup(boolean pickup) {
            this.pickup = pickup;
        }

        @Override
        public String toString() {
            return "ShippingMethodDetail{" +
                    "shippingMethod='" + shippingMethod + '\'' +
                    ", type=" + type +
                    ", pickup=" + pickup +
                    '}';
        }
    }
}
