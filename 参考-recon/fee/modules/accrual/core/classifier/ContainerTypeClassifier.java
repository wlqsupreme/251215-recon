package org.bsq.tms.fee.modules.accrual.core.classifier;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 整柜散货分类器
 * 根据柜型判断整柜还是散货（入库业务专用）
 * 
 * <p>核心功能：
 * <ul>
 *   <li>判断是否为整柜</li>
 *   <li>判断是否为散货</li>
 *   <li>获取柜型详细信息</li>
 * </ul>
 * 
 * <p>分类规则（根据流程图）：
 * <ul>
 *   <li>整柜：20GP、40GP、40HQ、40NOR、45HQ</li>
 *   <li>散货：FTL、LCL、LTL 或明细多仓</li>
 * </ul>
 */
@Slf4j
@Component
public class ContainerTypeClassifier {

    // 整柜柜型关键词
    private static final String[] FULL_CONTAINER_KEYWORDS = {
            "20GP", "40GP", "40HQ", "40NOR", "45HQ",
            "20'GP", "40'GP", "40'HQ", "40'NOR", "45'HQ"
    };

    // 散货柜型关键词
    private static final String[] LCL_KEYWORDS = {
            "FTL", "LCL", "LTL", "散货", "拼箱"
    };

    /**
     * 判断是否为整柜
     * 根据流程图规则：20GP、40GP、40HQ、40NOR、45HQ 为整柜
     *
     * @param containerType 柜型/运输方式
     * @return true-整柜，false-散货或其他
     */
    public boolean isFullContainer(String containerType) {
        if (!StringUtils.hasText(containerType)) {
            return false;
        }

        String type = containerType.toUpperCase();
        for (String keyword : FULL_CONTAINER_KEYWORDS) {
            if (type.contains(keyword.toUpperCase())) {
                log.debug("识别为整柜: containerType={}, keyword={}", containerType, keyword);
                return true;
            }
        }

        return false;
    }

    /**
     * 判断是否为散货
     * 根据流程图规则：FTL、LCL、LTL 为散货
     *
     * @param containerType 柜型/运输方式
     * @return true-散货，false-整柜或其他
     */
    public boolean isLCL(String containerType) {
        if (!StringUtils.hasText(containerType)) {
            return true;
        }
        String type = containerType.toUpperCase();
        for (String keyword : LCL_KEYWORDS) {
            if (type.contains(keyword.toUpperCase())) {
                log.debug("识别为散货: containerType={}, keyword={}", containerType, keyword);
                return true;
            }
        }

        return false;
    }

    /**
     * 判断是否为明细多仓
     * 如果明细数据包含多个仓库，也视为散货
     *
     * @param warehouseCodes 仓库代码列表
     * @return true-明细多仓（散货），false-单仓
     */
    public boolean isMultiWarehouse(List<String> warehouseCodes) {
        if (warehouseCodes == null || warehouseCodes.isEmpty()) {
            return false;
        }

        // 去重后判断是否多仓
        long distinctCount = warehouseCodes.stream()
                .filter(StringUtils::hasText)
                .distinct()
                .count();

        boolean isMulti = distinctCount > 1;
        if (isMulti) {
            log.debug("识别为明细多仓（散货）: warehouseCount={}", distinctCount);
        }

        return isMulti;
    }

    /**
     * 分类柜型
     * 返回柜型的分类结果
     *
     * @param containerType 柜型/运输方式
     * @return 柜型分类枚举
     */
    public ContainerCategory classify(String containerType) {
        if (!StringUtils.hasText(containerType)) {
            log.debug("柜型为空，返回 UNKNOWN");
            return ContainerCategory.UNKNOWN;
        }

        // 优先判断整柜
        if (isFullContainer(containerType)) {
            return ContainerCategory.FULL_CONTAINER;
        }

        // 判断散货
        if (isLCL(containerType)) {
            return ContainerCategory.LCL;
        }

        // 未识别
        log.debug("未识别的柜型: {}", containerType);
        return ContainerCategory.UNKNOWN;
    }

    /**
     * 获取柜型的详细分类结果
     * 包含柜型类别、是否多仓等信息
     *
     * @param containerType  柜型/运输方式
     * @param warehouseCodes 仓库代码列表（用于判断是否多仓）
     * @return 柜型详细分类结果
     */
    public ContainerDetail classifyDetail(String containerType, Integer containerCount, List<String> warehouseCodes) {
        ContainerDetail detail = new ContainerDetail();
        detail.setContainerType(containerType);

        if (!StringUtils.hasText(containerType)) {
            detail.setCategory(ContainerCategory.UNKNOWN);
            detail.setFullContainer(false);
            detail.setLcl(false);
            detail.setMultiWarehouse(false);
            return detail;
        }

        // 判断柜型类别
        boolean isFullContainer = isFullContainer(containerType);
        boolean isLcl = isLCL(containerType);
        boolean isMultiWarehouse = isMultiWarehouse(warehouseCodes);

        detail.setFullContainer(isFullContainer);
        detail.setLcl(isLcl);
        detail.setMultiWarehouse(isMultiWarehouse);

        // 确定最终分类
        if (isFullContainer&&containerCount>0) {
            detail.setCategory(ContainerCategory.FULL_CONTAINER);
        } else if (isLcl || isMultiWarehouse || containerCount==0) {
            // 散货或明细多仓都归类为散货
            detail.setCategory(ContainerCategory.LCL);
        } else {
            detail.setCategory(ContainerCategory.UNKNOWN);
        }

        log.debug("柜型分类详情: containerType={}, category={}, isFullContainer={}, isLCL={}, isMultiWarehouse={}", 
                containerType, detail.getCategory(), isFullContainer, isLcl, isMultiWarehouse);

        return detail;
    }

    /**
     * 根据柜型判断入库方式
     * 根据流程图规则：整柜是按箱，散货是按托
     *
     * @param containerType 柜型/运输方式
     * @return 入库方式（按箱/按托）
     */
    public InboundMethod getInboundMethod(String containerType) {
        if (isFullContainer(containerType)) {
            log.debug("整柜入库，按箱计费: containerType={}", containerType);
            return InboundMethod.BY_BOX;
        } else if (isLCL(containerType)) {
            log.debug("散货入库，按托计费: containerType={}", containerType);
            return InboundMethod.BY_PALLET;
        } else {
            log.debug("未识别柜型，默认按箱计费: containerType={}", containerType);
            return InboundMethod.BY_BOX; // 默认按箱
        }
    }

    /**
     * 柜型类别枚举
     */
    public enum ContainerCategory {
        FULL_CONTAINER("整柜"),
        LCL("散货"),
        UNKNOWN("未知");

        private final String description;

        ContainerCategory(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 入库方式枚举
     */
    public enum InboundMethod {
        BY_BOX("按箱"),
        BY_PALLET("按托");

        private final String description;

        InboundMethod(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 柜型详细分类结果
     */
    public static class ContainerDetail {
        private String containerType;          // 原始柜型
        private ContainerCategory category;    // 柜型类别
        private boolean fullContainer;         // 是否整柜
        private boolean lcl;                   // 是否散货
        private boolean multiWarehouse;        // 是否明细多仓

        // Getters and Setters
        public String getContainerType() {
            return containerType;
        }

        public void setContainerType(String containerType) {
            this.containerType = containerType;
        }

        public ContainerCategory getCategory() {
            return category;
        }

        public void setCategory(ContainerCategory category) {
            this.category = category;
        }

        public boolean isFullContainer() {
            return fullContainer;
        }

        public void setFullContainer(boolean fullContainer) {
            this.fullContainer = fullContainer;
        }

        public boolean isLcl() {
            return lcl;
        }

        public void setLcl(boolean lcl) {
            this.lcl = lcl;
        }

        public boolean isMultiWarehouse() {
            return multiWarehouse;
        }

        public void setMultiWarehouse(boolean multiWarehouse) {
            this.multiWarehouse = multiWarehouse;
        }

        @Override
        public String toString() {
            return "ContainerDetail{" +
                    "containerType='" + containerType + '\'' +
                    ", category=" + category +
                    ", fullContainer=" + fullContainer +
                    ", lcl=" + lcl +
                    ", multiWarehouse=" + multiWarehouse +
                    '}';
        }
    }
}
