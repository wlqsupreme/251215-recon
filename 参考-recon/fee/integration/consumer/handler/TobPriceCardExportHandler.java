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
import org.bsq.tms.fee.modules.pricecard.domain.dto.PriceCardExportParam;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCard;
import org.bsq.tms.fee.modules.pricecard.domain.entity.PriceCardBinding;
import org.bsq.tms.fee.modules.pricecard.domain.entity.TobPriceCardItem;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardBindingMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.PriceCardMapper;
import org.bsq.tms.fee.modules.pricecard.mapper.TobPriceCardItemMapper;
import org.bsq.tms.fee.modules.pricecard.validator.TobPriceCardValidator;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class TobPriceCardExportHandler implements ICustomerCommonService {
    private final PriceCardMapper priceCardMapper;
    private final PriceCardBindingMapper priceCardBindingMapper;
    private final TobPriceCardItemMapper tobPriceCardItemMapper;


    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final DictHandler dictHandler;

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出ToB尾程价卡详情, taskId: {}", task.getId());

            // 1. 解析参数
            PriceCardExportParam param = JSON.parseObject(task.getParamJson(), PriceCardExportParam.class);
            Long priceCardId = param.getPriceCardId();

            // 2. 查询价卡基本信息
            PriceCard priceCard = priceCardMapper.selectById(priceCardId);
            if (priceCard == null) {
                throw new IllegalArgumentException("价卡不存在，ID: " + priceCardId);
            }

            // 3. 查询价卡费用项
            LambdaQueryWrapper<TobPriceCardItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TobPriceCardItem::getPriceCardId, priceCardId);
            wrapper.orderByAsc(TobPriceCardItem::getId);
            List<TobPriceCardItem> items = tobPriceCardItemMapper.selectList(wrapper);

            // 4. 查询服务商信息
            String providerNames = getProviderNames(priceCardId, "tob");

            // 5. 获取ToB价卡字典映射并优化为O(1)查询结构
            Map<String, Map<String, String>> dictCodeToValueMap = dictHandler.queryDictCodeToItemTextToValueByCodeList(TobPriceCardValidator.DICT_CODES);
            Map<String, Map<String, String>> optimizedDictMap = convertDictMappingForO1Query(dictCodeToValueMap);

            // 6. 生成Excel文件
            String fileName = "ToB尾程价卡详情_" + priceCard.getPriceCardName() + "_" +
                    LocalDateTime.now().format(TIMESTAMP_FORMATTER) + ".xlsx";

            // 生成本地临时文件
            String tempDir = System.getProperty("java.io.tmpdir");
            String tempFilePath = tempDir + File.separator + fileName;

            // 写入Excel文件
            createTobPriceCardExcel(tempFilePath, priceCard, items, providerNames, optimizedDictMap);

            log.info("ToB尾程价卡导出文件生成成功，本地路径: {}", tempFilePath);

            // 7. 上传到OSS
            String ossPath = "tobPriceCard/" + task.getId() + "/" + fileName;
            AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
            String uploadedPath = aliOssHandler.upload(tempFilePath, ServiceConstants.TMS_BASE + "/export", ossPath);

            log.info("ToB尾程价卡导出文件上传完成，OSS路径: {}", uploadedPath);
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
            log.error("导出2b仓库价卡失败, taskId: " + task.getId(), e);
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
     * 获取服务商名称
     */
    private String getProviderNames(Long priceCardId, String cardType) {
        LambdaQueryWrapper<PriceCardBinding> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PriceCardBinding::getPriceCardId, priceCardId)
                .eq(PriceCardBinding::getCardType, cardType);

        List<PriceCardBinding> bindings = priceCardBindingMapper.selectList(wrapper);
        if (bindings.isEmpty()) {
            return "";
        }

        // TODO: 根据referenceId查询服务商表获取服务商名称
        // 这里临时返回空字符串，需要根据实际的服务商表结构来实现
        return "";
    }

    /**
     * 创建ToB尾程价卡Excel文件（两行表头格式）
     */
    private void createTobPriceCardExcel(String filePath, PriceCard priceCard,
                                         List<TobPriceCardItem> items, String providerNames, Map<String, Map<String, String>> optimizedDictMap) throws IOException {

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("ToB尾程价卡详情");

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
                "价卡ID", priceCard.getId().toString(),
                "倍思奇服务商名称", providerNames,
                "国家", priceCard.getCountryCode(),
                "", ""  // 后面2个空列
        };

        for (int i = 0; i < header1Values.length; i++) {
            Cell cell = headerRow1.createCell(i);
            cell.setCellValue(header1Values[i]);
            cell.setCellStyle(headerStyle);
        }

        // 第二行表头：费用项字段名
        Row headerRow2 = sheet.createRow(1);
        String[] header2Values = {
                "起始仓FCcode", "目的仓FC code", "运输方式", "发货模式", "托盘类型",
                "数量范围", "价格", "计费单位", "币种", "生效时间"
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
            for (TobPriceCardItem item : items) {
                Row row = sheet.createRow(rowNum++);

                // 查询计费条件表达式（ToB价卡暂时不处理计费条件，因为字段中没有相关的条件列）
                // 注意：ToB价卡的表头没有计费条件相关字段，所以这里不需要查询计费条件

                // 填充数据（应用字典转换）
                setCellValue(row, 0, item.getOriginFcCode(), dataStyle);
                setCellValue(row, 1, item.getDestFcCode(), dataStyle);
                setCellValue(row, 2, convertDictValueToChinese(optimizedDictMap, TobPriceCardValidator.DICT_DELIVERY_MODE, item.getDeliveryMode()), dataStyle);
                setCellValue(row, 3, convertDictValueToChinese(optimizedDictMap, TobPriceCardValidator.DICT_SHIPPING_MODE, item.getShippingMode()), dataStyle);
                setCellValue(row, 4, convertDictValueToChinese(optimizedDictMap, TobPriceCardValidator.DICT_PALLET_TYPE, item.getPalletType()), dataStyle);
                setCellValue(row, 5, item.getQuantityRange(), dataStyle);
                setCellValue(row, 6, item.getPrice() != null ? item.getPrice().toString() : "", dataStyle);
                setCellValue(row, 7, item.getUnit(), dataStyle);
                setCellValue(row, 8, convertDictValueToChinese(optimizedDictMap, TobPriceCardValidator.DICT_CURRENT, item.getCurrency()), dataStyle);
                setCellValue(row, 9, item.getEffectiveDate() != null ? item.getEffectiveDate().toString() : "", dataStyle);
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

}

