package org.bsq.tms.fee.integration.consumer.handler;

import com.alibaba.fastjson.JSON;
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
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardCalculateResultDTO;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class TobPriceCardCalculateExportHandler implements ICustomerCommonService {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出ToB尾程价卡试算结果, taskId: {}", task.getId());

            // 1. 解析参数
            List<TobPriceCardCalculateResultDTO> results = JSON.parseArray(task.getParamJson(), TobPriceCardCalculateResultDTO.class);

            // 6. 生成Excel文件
            String fileName = "ToB尾程价卡试算结果_" +
                    LocalDateTime.now().format(TIMESTAMP_FORMATTER) + ".xlsx";

            // 生成本地临时文件
            String tempDir = System.getProperty("java.io.tmpdir");
            String tempFilePath = tempDir + File.separator + fileName;

            // 写入Excel文件
            createTobPriceCardCalculateExcel(tempFilePath, results);

            log.info("ToB尾程价卡试算结果导出文件生成成功，本地路径: {}", tempFilePath);

            // 7. 上传到OSS
            String ossPath = "tobPriceCard/" + task.getId() + "/" + fileName;
            AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
            String uploadedPath = aliOssHandler.upload(tempFilePath, ServiceConstants.TMS_BASE + "/export", ossPath);

            log.info("ToB尾程价卡试算结果导出文件上传完成，OSS路径: {}", uploadedPath);

            File tempFile = new File(tempFilePath);
            if (tempFile.exists()) {
                tempFile.delete();
            }
            builder.targetPath(uploadedPath);
            // 9.4 设置成功状态
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(fileName);
        } catch (Exception e) {
            log.error("导出2b尾程试算失败, taskId: " + task.getId(), e);
            String message = StringUtils.isNotBlank(e.getMessage()) ? e.getMessage() : "导出失败";
            message = message.length() > 500 ? message.substring(0, 500) : message;
            builder.reason(message);
            builder.taskStatusEnum(TaskStatusEnum.FAILED);
        }
        TaskResultVO result = builder.build();
        log.info("返回任务结果 - taskId: {}, status: {}", task.getId(), result.getTaskStatusEnum());
        return result;
    }

    private void createTobPriceCardCalculateExcel(String tempFilePath, List<TobPriceCardCalculateResultDTO> results) throws IOException{
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("ToB尾程试算结果");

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

        // 第二行表头：费用项字段名
        Row headerRow = sheet.createRow(0);
        String[] headerValues = {
                "服务商名称", "价卡ID", "价卡名称", "配送费（原币）", "币种",
                "配送费（美元）", "币种", "汇率"
        };

        for (int i = 0; i < headerValues.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headerValues[i]);
            cell.setCellStyle(headerStyle);
        }

        // 数据行
        int rowNum = 1;
        if (results.isEmpty()) {
            // 如果没有费用项，创建一个空数据行
            Row row = sheet.createRow(rowNum);
            for (int i = 0; i < headerValues.length; i++) {
                Cell cell = row.createCell(i);
                cell.setCellValue("");
                cell.setCellStyle(dataStyle);
            }
        } else {
            // 填充费用项数据
            for (TobPriceCardCalculateResultDTO item : results) {
                Row row = sheet.createRow(rowNum++);
                // 填充数据
                setCellValue(row, 0, item.getProviderName(), dataStyle);
                setCellValue(row, 1, item.getPriceCardId().toString(), dataStyle);
                setCellValue(row, 2, item.getPriceCardName(), dataStyle);
                setCellValue(row, 3, Objects.nonNull(item.getLocalDeliveryFee()) ? item.getLocalDeliveryFee().toString() : "", dataStyle);
                setCellValue(row, 4, item.getLocalCurrency(), dataStyle);
                setCellValue(row, 5, Objects.nonNull(item.getForeignDeliveryFee()) ? item.getForeignDeliveryFee().toString() : "", dataStyle);
                setCellValue(row, 6, item.getForeignCurrency(), dataStyle);
                setCellValue(row, 7, item.getRate(), dataStyle);
            }
        }

        // 设置列宽
        for (int i = 0; i < headerValues.length; i++) {
            sheet.autoSizeColumn(i);
            // 限制最大宽度
            if (sheet.getColumnWidth(i) > 8000) {
                sheet.setColumnWidth(i, 8000);
            }
        }

        // 写入文件
        try (FileOutputStream fos = new FileOutputStream(tempFilePath)) {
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

}

