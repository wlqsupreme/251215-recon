package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bestqi.oss.AliOssHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.bsq.tms.common.constants.ServiceConstants;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.PriceCardConstants;
import org.bsq.tms.fee.modules.base.domain.entity.BaseWarehouse;
import org.bsq.tms.fee.modules.base.mapper.BaseWarehouseMapper;
import org.bsq.tms.fee.modules.pricecard.domain.dto.PriceCardExportParam;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardItemExpression;
import org.bsq.tms.fee.modules.pricecard.domain.entity.WarehousePriceCardItem;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardBindingMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardItemExpressionMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.WarehousePriceCardItemMapper;
import org.bsq.tms.fee.modules.pricecard.validator.WarehousePriceCardValidator;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仓库价卡导入 Service 实现类
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class WarehousePriceCardExportHandler implements ICustomerCommonService {
    private final PriceCardMapper priceCardMapper;
    private final WarehousePriceCardItemMapper warehousePriceCardItemMapper;
    private final PriceCardBindingMapper priceCardBindingMapper;
    private final PriceCardItemExpressionMapper priceCardItemExpressionMapper;
    private final BaseWarehouseMapper baseWarehouseMapper;
    private final DictHandler dictHandler;


    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出仓库价卡详情, taskId: {}", task.getId());

            // 1. 解析参数
            PriceCardExportParam param = JSON.parseObject(task.getParamJson(), PriceCardExportParam.class);
            Long priceCardId = param.getPriceCardId();
            // 2. 查询价卡基本信息
            PriceCard priceCard = priceCardMapper.selectById(priceCardId);
            if (priceCard == null) {
                throw new IllegalArgumentException("价卡不存在，ID: " + priceCardId);
            }

            // 3. 查询价卡费用项
            LambdaQueryWrapper<WarehousePriceCardItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(WarehousePriceCardItem::getPriceCardId, priceCardId);
            wrapper.orderByAsc(WarehousePriceCardItem::getId);
            List<WarehousePriceCardItem> items = warehousePriceCardItemMapper.selectList(wrapper);


            Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(WarehousePriceCardValidator.DICT_CODES_WITH_BILLING_UNIT);

            // 4. 查询关联仓库信息
            String warehouseNames = getWarehouseNames(priceCardId, PriceCardConstants.CardType.WAREHOUSE);

            // 5. 优化字典映射为O(1)查询结构
            Map<String, Map<String, String>> optimizedDictMap = convertDictMappingForO1Query(dictCodeToValueMap);

            // 6. 生成Excel文件
            String fileName = "仓库价卡详情_" + priceCard.getPriceCardName() + "_" +
                    LocalDateTime.now().format(TIMESTAMP_FORMATTER) + ".xlsx";

            // 生成本地临时文件
            String tempDir = System.getProperty("java.io.tmpdir");
            String tempFilePath = tempDir + File.separator + fileName;

            // 写入Excel文件
            createWarehousePriceCardExcel(tempFilePath, priceCard, items, warehouseNames, optimizedDictMap);

            log.info("仓库价卡导出文件生成成功，本地路径: {}", tempFilePath);

            // 7. 上传到OSS
            String ossPath = "warehousePriceCard/" + task.getId() + "/" + fileName;
            AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
            String uploadedPath = aliOssHandler.upload(tempFilePath, ServiceConstants.TMS_BASE + "/export", ossPath);
            log.info("仓库价卡导出文件上传完成，OSS路径: {}", uploadedPath);

            // 9. 删除本地临时文件
            File tempFile = new File(tempFilePath);
            if (tempFile.exists()) {
                tempFile.delete();
            }
            builder.targetPath(uploadedPath);
            // 9.4 设置成功状态
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(fileName);
        } catch (Exception e) {
            log.error("导出仓库价卡失败, taskId: " + task.getId(), e);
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
     * 创建仓库价卡Excel文件（两行表头格式）
     */
    private void createWarehousePriceCardExcel(String filePath, PriceCard priceCard,
                                               List<WarehousePriceCardItem> items, String warehouseNames, Map<String, Map<String, String>> optimizedDictMap) throws IOException {

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("仓库价卡详情");

        // 创建字体和样式
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 12);

        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.setFont(headerFont);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        headerStyle.setBorderTop(BorderStyle.THIN);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setBorderLeft(BorderStyle.THIN);
        headerStyle.setBorderRight(BorderStyle.THIN);

        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setAlignment(HorizontalAlignment.LEFT);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        dataStyle.setBorderTop(BorderStyle.THIN);
        dataStyle.setBorderBottom(BorderStyle.THIN);
        dataStyle.setBorderLeft(BorderStyle.THIN);
        dataStyle.setBorderRight(BorderStyle.THIN);

        // 第一行表头：价卡基本信息
        Row headerRow1 = sheet.createRow(0);
        String[] header1Values = {
                "价卡名称", priceCard.getPriceCardName(),
                "国家", priceCard.getCountryCode(),
                "币种", priceCard.getCurrency(),
                "关联仓库", warehouseNames,
                "", "", "", "", "", "", "", "", "", "", "", ""  // 后面10个空列
        };

        for (int i = 0; i < header1Values.length; i++) {
            Cell cell = headerRow1.createCell(i);
            cell.setCellValue(header1Values[i]);
            cell.setCellStyle(headerStyle);
        }

        // 第二行表头：费用项字段名
        Row headerRow2 = sheet.createRow(1);
        String[] header2Values = {
                "费项分类", "费用项", "国际运输方式", "入库方式", "入库属性", "库存类型",
                "派送方式", "订单属性", "计费条件1", "条件规则1", "计费条件2", "条件规则2",
                "收费金额1", "单位1", "收费金额2", "单位2", "封顶费", "参与分仓分渠道"
        };

        for (int i = 0; i < header2Values.length; i++) {
            Cell cell = headerRow2.createCell(i);
            cell.setCellValue(header2Values[i]);
            cell.setCellStyle(headerStyle);
        }

        // 数据行
        int rowNum = 2;
        if (items.isEmpty()) {
            // 如果没有费用项，创建一个空数据行
            Row row = sheet.createRow(rowNum);
            for (int i = 0; i < header2Values.length; i++) {
                Cell cell = row.createCell(i);
                cell.setCellValue("");
                cell.setCellStyle(dataStyle);
            }
        } else {
            // 填充费用项数据
            for (WarehousePriceCardItem item : items) {
                Row row = sheet.createRow(rowNum++);

                // 查询计费条件表达式
                List<PriceCardItemExpression> expressions = queryPriceCardItemExpressions(item.getId(), PriceCardConstants.CardType.WAREHOUSE);

                // 填充数据（应用字典转换）
                setCellValue(row, 0, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_FEE_CATEGORY, item.getFeeCategory()), dataStyle);
                setCellValue(row, 1, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_FEE_ITEM, item.getFeeItem()), dataStyle);
                setCellValue(row, 2, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_TRANSPORT_MODE, item.getTransportMode()), dataStyle);
                setCellValue(row, 3, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_INBOUND_MODE, item.getInboundMode()), dataStyle);
                setCellValue(row, 4, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_INBOUND_ATTR, item.getInboundAttr()), dataStyle);
                setCellValue(row, 5, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_INVENTORY_TYPE, item.getInventoryType()), dataStyle);
                setCellValue(row, 6, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_DELIVERY_MODE, item.getDeliveryMode()), dataStyle);
                setCellValue(row, 7, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_ORDER_ATTR, item.getOrderAttr()), dataStyle);

                // 计费条件1和条件规则1（第1条表达式记录）
                if (expressions.size() > 0) {
                    PriceCardItemExpression expr1 = expressions.get(0);
                    setCellValue(row, 8, expr1.getConditionNameCn(), dataStyle);  // 计费条件1
                    setCellValue(row, 9, expr1.getConditionExpressionName(), dataStyle);  // 条件规则1
                } else {
                    setCellValue(row, 8, "", dataStyle);
                    setCellValue(row, 9, "", dataStyle);
                }

                // 计费条件2和条件规则2（第2条表达式记录）
                if (expressions.size() > 1) {
                    PriceCardItemExpression expr2 = expressions.get(1);
                    setCellValue(row, 10, expr2.getConditionNameCn(), dataStyle);  // 计费条件2
                    setCellValue(row, 11, expr2.getConditionExpressionName(), dataStyle);  // 条件规则2
                } else {
                    setCellValue(row, 10, "", dataStyle);
                    setCellValue(row, 11, "", dataStyle);
                }

                // 收费金额和单位（应用字典转换）
                setCellValue(row, 12, item.getChargedAmount1() != null ? item.getChargedAmount1().toString() : "", dataStyle);
                setCellValue(row, 13, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_BILLING_UNIT, item.getBillingUnit1()), dataStyle);
                setCellValue(row, 14, item.getChargedAmount2() != null ? item.getChargedAmount2().toString() : "", dataStyle);
                setCellValue(row, 15, convertDictValueToChinese(optimizedDictMap, WarehousePriceCardValidator.DICT_BILLING_UNIT, item.getBillingUnit2()), dataStyle);
                setCellValue(row, 16, item.getMaxCharge() != null ? item.getMaxCharge().toString() : "", dataStyle);
                setCellValue(row, 17, Objects.equals(1, item.getParticipateAllocation()) ? "是" : "否", dataStyle);
            }
        }

        // 设置列宽
        for (int i = 0; i < header2Values.length; i++) {
            sheet.autoSizeColumn(i);
            // 限制最大宽度
            if (sheet.getColumnWidth(i) > 8000) {
                sheet.setColumnWidth(i, 8000);
            }
        }

        // 写入文件
        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            workbook.write(fos);
        }

        workbook.close();
    }

    /**
     * 设置单元格值的辅助方法
     */
    private void setCellValue(Row row, int columnIndex, String value, CellStyle style) {
        Cell cell = row.createCell(columnIndex);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    /**
     * 将数据库字典值转换为中文显示（O(1)查询）
     * @param optimizedDictMap 优化后的字典映射 Map<dictCode, Map<英文值, 中文值>>
     * @param dictCode 字典类型
     * @param dbValue 数据库中的英文值
     * @return 对应的中文值，如果找不到则返回原值
     */
    private String convertDictValueToChinese(Map<String, Map<String, String>> optimizedDictMap, String dictCode, String dbValue) {
        if (StrUtil.isBlank(dbValue)) {
            return "";
        }

        Map<String, String> dictMap = optimizedDictMap.get(dictCode);
        if (dictMap == null) {
            log.warn("未找到字典类型: {}", dictCode);
            return dbValue;
        }

        return dictMap.getOrDefault(dbValue, dbValue);
    }

    /**
     * 查询价卡费用项的计费条件表达式
     * @param cardItemId 费用项ID
     * @param cardType 价卡类型
     * @return 按sort_order排序的表达式列表
     */
    private List<PriceCardItemExpression> queryPriceCardItemExpressions(Long cardItemId, String cardType) {
        if (cardItemId == null) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<PriceCardItemExpression> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PriceCardItemExpression::getCardItemId, cardItemId)
                .eq(PriceCardItemExpression::getCardType, cardType)
                .orderByAsc(PriceCardItemExpression::getSortOrder);

        List<PriceCardItemExpression> expressions = priceCardItemExpressionMapper.selectList(wrapper);
        return expressions != null ? expressions : new ArrayList<>();
    }


    /**
     * @param dictCodeToValueMap 原始字典映射 Map<dictCode, Map<中文值, 英文值>>
     * @return 优化后的映射 Map<dictCode, Map<英文值, 中文值>>
     */
    private Map<String, Map<String, String>> convertDictMappingForO1Query(Map<String, Map<String, String>> dictCodeToValueMap) {
        Map<String, Map<String, String>> optimizedMap = new HashMap<>();

        for (Map.Entry<String, Map<String, String>> dictEntry : dictCodeToValueMap.entrySet()) {
            String dictCode = dictEntry.getKey();
            Map<String, String> originalMap = dictEntry.getValue();

            // 反转映射：从 Map<中文, 英文> 转换为 Map<英文, 中文>
            Map<String, String> reversedMap = new HashMap<>();
            for (Map.Entry<String, String> entry : originalMap.entrySet()) {
                reversedMap.put(entry.getValue(), entry.getKey());
            }
            optimizedMap.put(dictCode, reversedMap);
        }

        return optimizedMap;
    }

    /**
     * 获取仓库名称
     */
    private String getWarehouseNames(Long priceCardId, String cardType) {
        LambdaQueryWrapper<PriceCardBinding> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PriceCardBinding::getPriceCardId, priceCardId)
                .eq(PriceCardBinding::getCardType, cardType);

        List<PriceCardBinding> bindings = priceCardBindingMapper.selectList(wrapper);
        if (bindings.isEmpty()) {
            return "";
        }

        List<Long> warehouseIds = bindings.stream()
                .map(PriceCardBinding::getReferenceId)
                .collect(Collectors.toList());

        LambdaQueryWrapper<BaseWarehouse> whWrapper = new LambdaQueryWrapper<>();
        whWrapper.select(BaseWarehouse::getWarehouseDesc)
                .in(BaseWarehouse::getId, warehouseIds);
        List<BaseWarehouse> warehouses = baseWarehouseMapper.selectList(whWrapper);

        return warehouses.stream()
                .map(BaseWarehouse::getWarehouseDesc)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining("；"));
    }

}

