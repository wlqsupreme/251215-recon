package org.bsq.tms.fee.integration.consumer.handler;

import com.alibaba.excel.EasyExcel;
import com.alibaba.fastjson.JSON;
import com.bestqi.oss.AliOssHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.ServiceConstants;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisExportDTO;
import org.bsq.tms.fee.modules.base.domain.dto.OrderPriceAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.service.IOrderPriceAnalysisService;
import org.jeecg.bestqi.UserContext;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单价格分析导出处理器
 *
 * @author tms
 * @since 2025-11-19
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderPriceAnalysisExportHandler implements ICustomerCommonService {

    private final IOrderPriceAnalysisService orderPriceAnalysisService;

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出订单价格分析, taskId: {}", task.getId());

            // 1. 解析参数
            OrderPriceAnalysisQueryRequest request = JSON.parseObject(task.getParamJson(), OrderPriceAnalysisQueryRequest.class);

            // 2. 查询数据
            List<OrderPriceAnalysisExportDTO> rawDataList = orderPriceAnalysisService.queryExportData(request);
            log.info("查询到 {} 条原始订单价格分析数据", rawDataList.size());

            // 3. 处理数据：合并尾程费数据
            List<OrderPriceAnalysisExportDTO> processedDataList = processExportData(rawDataList);
            log.info("处理后得到 {} 条导出数据", processedDataList.size());

            // 4. 生成Excel文件
            String fileName = "订单价格分析_" + LocalDateTime.now().format(TIMESTAMP_FORMATTER) + ".xlsx";

            // 生成本地临时文件
            String tempDir = System.getProperty("java.io.tmpdir");
            String tempFilePath = tempDir + File.separator + fileName;

            // 使用EasyExcel写入文件
            EasyExcel.write(tempFilePath, OrderPriceAnalysisExportDTO.class)
                    .sheet("订单价格分析")
                    .doWrite(processedDataList);

            log.info("订单价格分析导出文件生成成功，本地路径: {}", tempFilePath);

            // 5. 上传到OSS
            String ossPath = "orderPriceAnalysis/" + task.getId() + "/" + fileName;
            AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
            String uploadedPath = aliOssHandler.upload(tempFilePath, ServiceConstants.TMS_FEE + "/export/orderPriceAnalysis", ossPath);

            log.info("订单价格分析导出文件上传完成，OSS路径: {}", uploadedPath);

            // 6. 删除本地临时文件
            File tempFile = new File(tempFilePath);
            if (tempFile.exists()) {
                tempFile.delete();
            }

            builder.targetPath(uploadedPath);
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(fileName);
        } catch (Exception e) {
            log.error("导出订单价格分析失败, taskId: " + task.getId(), e);
            String message = StringUtils.isNotBlank(e.getMessage()) ? e.getMessage() : "导出失败";
            message = message.length() > 500 ? message.substring(0, 500) : message;
            builder.reason(message);
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
        }
        TaskResultVO result = builder.build();
        log.info("返回任务结果 - taskId: {}, status: {}", task.getId(), result.getTaskStatusEnum());
        return result;
    }

    /**
     * 处理导出数据
     * <p>
     * 处理逻辑：
     * 1. fee_type = 1 (操作费): 有几条费用明细就展示几条数据，直接输出
     * 2. fee_type = 2 (尾程费): 有几条费用明细就展示几条数据，但每条要合并该订单的所有item信息
     *    - item用逗号拼接
     *    - 海外仓SKU用逗号拼接
     *    - 数量相加
     *    - 重量叠加
     *    - 长宽高最短边叠加，其他两个边长不叠加
     *
     * @param rawDataList 原始数据（SQL笛卡尔积结果）
     * @return 处理后的数据
     */
    private List<OrderPriceAnalysisExportDTO> processExportData(List<OrderPriceAnalysisExportDTO> rawDataList) {
        List<OrderPriceAnalysisExportDTO> result = new ArrayList<>();

        // 按费用类型分组处理
        Map<String, List<OrderPriceAnalysisExportDTO>> groupByFeeType = rawDataList.stream()
                .collect(Collectors.groupingBy(
                        dto -> dto.getFeeTypeText() != null ? dto.getFeeTypeText() : "",
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        // 1. 处理操作费：直接输出，不做合并
        List<OrderPriceAnalysisExportDTO> operatingFeeList = groupByFeeType.get("操作费");
        if (operatingFeeList != null) {
            result.addAll(operatingFeeList);
        }

        // 2. 处理尾程费：按订单号+费用明细分组，合并item信息
        List<OrderPriceAnalysisExportDTO> lastMileFeeList = groupByFeeType.get("尾程费");
        if (lastMileFeeList != null && !lastMileFeeList.isEmpty()) {
            result.addAll(processLastMileFeeData(lastMileFeeList));
        }

        // 3. 处理其他费用类型（如果有）
        for (Map.Entry<String, List<OrderPriceAnalysisExportDTO>> feeTypeEntry : groupByFeeType.entrySet()) {
            String feeType = feeTypeEntry.getKey();
            if (!"操作费".equals(feeType) && !"尾程费".equals(feeType)) {
                result.addAll(feeTypeEntry.getValue());
            }
        }

        return result;
    }

    /**
     * 处理尾程费数据
     * <p>
     * 按照 主表ID + 费用明细信息 分组，合并每组的item信息
     *
     * @param dataList 尾程费原始数据
     * @return 处理后的尾程费数据
     */
    private List<OrderPriceAnalysisExportDTO> processLastMileFeeData(List<OrderPriceAnalysisExportDTO> dataList) {
        List<OrderPriceAnalysisExportDTO> result = new ArrayList<>();

        // 按 主表ID + 费用明细信息 分组（确保同一个费用明细的所有item被合并）
        Map<String, List<OrderPriceAnalysisExportDTO>> groupByFeeDetail = dataList.stream()
                .collect(Collectors.groupingBy(
                        dto -> buildFeeDetailKey(dto),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        // 处理每个费用明细组
        for (List<OrderPriceAnalysisExportDTO> group : groupByFeeDetail.values()) {
            if (!group.isEmpty()) {
                OrderPriceAnalysisExportDTO mergedData = mergeLastMileFeeData(group);
                result.add(mergedData);
            }
        }

        return result;
    }

    /**
     * 构建费用明细分组Key
     * <p>
     * Key = 主表ID + 费用类型编码 + 费用名称 + 费用金额 + 币种 + 汇率
     * 这样可以确保同一条费用明细的所有item被分到同一组
     *
     * @param dto 数据
     * @return 分组Key
     */
    private String buildFeeDetailKey(OrderPriceAnalysisExportDTO dto) {
        return String.format("%s|%s|%s|%s|%s|%s",
                dto.getId() != null ? dto.getId().toString() : "",
                dto.getExpenseType() != null ? dto.getExpenseType() : "",
                dto.getExpenseTypeDictText() != null ? dto.getExpenseTypeDictText() : "",
                dto.getExpenseAmount() != null ? dto.getExpenseAmount().toPlainString() : "",
                dto.getCurrencyCode() != null ? dto.getCurrencyCode() : "",
                dto.getCurrencyRate() != null ? dto.getCurrencyRate().toPlainString() : ""
        );
    }

    /**
     * 合并尾程费数据
     * <p>
     * 合并规则：
     * - item用逗号拼接（去重）
     * - 海外仓SKU用逗号拼接（去重）
     * - 数量相加
     * - 重量叠加
     * - 长宽高的最短边叠加，其他两个边长取最大值（不叠加）
     *
     * @param dataList 尾程费数据列表（同一个费用明细的所有item）
     * @return 合并后的数据
     */
    private OrderPriceAnalysisExportDTO mergeLastMileFeeData(List<OrderPriceAnalysisExportDTO> dataList) {
        if (dataList.isEmpty()) {
            return new OrderPriceAnalysisExportDTO();
        }

        // 取第一条作为基础数据
        OrderPriceAnalysisExportDTO mergedData = new OrderPriceAnalysisExportDTO();
        OrderPriceAnalysisExportDTO firstData = dataList.get(0);

        // 复制主表数据
        copyMainTableData(mergedData, firstData);

        // 合并Item（去重后拼接）
        Set<String> itemSet = new LinkedHashSet<>();
        for (OrderPriceAnalysisExportDTO data : dataList) {
            if (StringUtils.isNotBlank(data.getItem())) {
                itemSet.add(data.getItem());
            }
        }
        mergedData.setItem(String.join(",", itemSet));

        // 合并海外仓SKU（去重后拼接）
        Set<String> skuSet = new LinkedHashSet<>();
        for (OrderPriceAnalysisExportDTO data : dataList) {
            if (StringUtils.isNotBlank(data.getOverseasWarehouseSku())) {
                skuSet.add(data.getOverseasWarehouseSku());
            }
        }
        mergedData.setOverseasWarehouseSku(String.join(",", skuSet));

        // 数量相加
        int totalQty = dataList.stream()
                .filter(data -> data.getQty() != null)
                .mapToInt(OrderPriceAnalysisExportDTO::getQty)
                .sum();
        mergedData.setQty(totalQty);

        // 重量叠加
        BigDecimal totalWeight = dataList.stream()
                .filter(data -> data.getInnerBoxGrossWeight() != null)
                .map(OrderPriceAnalysisExportDTO::getInnerBoxGrossWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        mergedData.setInnerBoxGrossWeight(totalWeight);

        // 长宽高处理：最短边叠加，其他两边取最大值
        DimensionResult dimensionResult = calculateDimensions(dataList);
        mergedData.setInnerBoxHeight(dimensionResult.getShortestEdgeSum());
        mergedData.setInnerBoxWide(dimensionResult.getMaxWide());
        mergedData.setInnerBoxLong(dimensionResult.getMaxLong());

        // 复制费用数据（取第一条，因为同一个费用明细的费用信息都一样）
        copyFeeData(mergedData, firstData);

        return mergedData;
    }

    /**
     * 计算长宽高维度
     * <p>
     * 规则：
     * 1. 对每个item，找出其最短边，累加所有item的最短边
     * 2. 其他两个较长的边，取所有item中的最大值
     *
     * @param dataList 数据列表
     * @return 维度计算结果
     */
    private DimensionResult calculateDimensions(List<OrderPriceAnalysisExportDTO> dataList) {
        BigDecimal shortestEdgeSum = BigDecimal.ZERO;
        DimensionResult result = new DimensionResult();
        for (OrderPriceAnalysisExportDTO data : dataList) {
            BigDecimal height = data.getInnerBoxHeight() != null ? data.getInnerBoxHeight() : BigDecimal.ZERO;
            BigDecimal wide = data.getInnerBoxWide() != null ? data.getInnerBoxWide() : BigDecimal.ZERO;
            BigDecimal length = data.getInnerBoxLong() != null ? data.getInnerBoxLong() : BigDecimal.ZERO;

            // 将三个边长放入列表并排序
            List<BigDecimal> edges = new ArrayList<>();
            edges.add(height);
            edges.add(wide);
            edges.add(length);
            edges.sort(BigDecimal::compareTo);
            if (Objects.isNull(result.getMaxLong()) || result.getMaxLong().compareTo(length) < 0) {
                result.setMaxLong(length);
            }
            if (Objects.isNull(result.getMaxWide()) || result.getMaxWide().compareTo(wide) < 0) {
                result.setMaxWide(wide);
            }
            if (Objects.isNull(result.getShortestEdgeSum()) || result.getShortestEdgeSum().compareTo(height) < 0) {
                result.setShortestEdgeSum(height);
            }
            // 最短边（edges[0]）累加
            shortestEdgeSum = shortestEdgeSum.add(edges.get(0));

        }


        result.setShortestEdgeSum(shortestEdgeSum);
        return result;
    }

    /**
     * 维度计算结果
     */
    private static class DimensionResult {
        private BigDecimal shortestEdgeSum;  // 最短边累加和
        private BigDecimal maxLong;         // 较长边1的最大值
        private BigDecimal maxWide;           // 较长边2的最大值

        public BigDecimal getShortestEdgeSum() {
            return shortestEdgeSum;
        }

        public void setShortestEdgeSum(BigDecimal shortestEdgeSum) {
            this.shortestEdgeSum = shortestEdgeSum;
        }

        public BigDecimal getMaxLong() {
            return maxLong;
        }

        public void setMaxLong(BigDecimal maxHeight) {
            this.maxLong = maxHeight;
        }

        public BigDecimal getMaxWide() {
            return maxWide;
        }

        public void setMaxWide(BigDecimal maxWide) {
            this.maxWide = maxWide;
        }
    }

    /**
     * 复制主表数据
     */
    private void copyMainTableData(OrderPriceAnalysisExportDTO target, OrderPriceAnalysisExportDTO source) {
        target.setPlatformOrderNo(source.getPlatformOrderNo());
        target.setOrderCode(source.getOrderCode());
        target.setWarehouseOrderCode(source.getWarehouseOrderCode());
        target.setPlatformPaidDate(source.getPlatformPaidDate());
        target.setVerifyDate(source.getVerifyDate());
        target.setPlatform(source.getPlatform());
        target.setWarehouseCode(source.getWarehouseCode());
        target.setShopName(source.getShopName());
        target.setCountryCode(source.getCountryCode());
        target.setState(source.getState());
        target.setShippingMethodName(source.getShippingMethodName());
        target.setShippingMethod(source.getShippingMethod());
        target.setModel(source.getModel());
        target.setPostalCode(source.getPostalCode());
        target.setPostalCodePrefix(source.getPostalCodePrefix());
        target.setPriceShipFee(source.getPriceShipFee());
        target.setPriceCurrencyCode(source.getPriceCurrencyCode());
        target.setPriceBasicFee(source.getPriceBasicFee());
        target.setPriceOtherFee(source.getPriceOtherFee());
        target.setPriceOperatingFee(source.getPriceOperatingFee());
        target.setId(source.getId());
        target.setReferenceId(source.getReferenceId());
    }

    /**
     * 复制费用数据
     */
    private void copyFeeData(OrderPriceAnalysisExportDTO target, OrderPriceAnalysisExportDTO source) {
        target.setFeeTypeText(source.getFeeTypeText());
        target.setExpenseTypeDictText(source.getExpenseTypeDictText());
        target.setExpenseType(source.getExpenseType());
        target.setExpenseAmount(source.getExpenseAmount());
        target.setUnitPrice(source.getUnitPrice());
        target.setCurrencyCode(source.getCurrencyCode());
        target.setCurrencyRate(source.getCurrencyRate());
        target.setRmbAmount(source.getRmbAmount());
        target.setFeeUpdatedTime(source.getFeeUpdatedTime());
    }
}

