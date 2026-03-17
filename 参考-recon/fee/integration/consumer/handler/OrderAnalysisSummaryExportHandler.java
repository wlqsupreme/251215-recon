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
import org.bsq.tms.fee.modules.base.domain.dto.OrderAnalysisQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.OrderAnalysisSummaryVO;
import org.bsq.tms.fee.modules.base.mapper.OrderAnalysisMapper;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 订单总表导出处理器
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderAnalysisSummaryExportHandler implements ICustomerCommonService {

    private final OrderAnalysisMapper orderAnalysisMapper;

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出订单总表, taskId: {}", task.getId());

            // 1. 解析参数
            OrderAnalysisQueryRequest request = JSON.parseObject(task.getParamJson(), OrderAnalysisQueryRequest.class);

            // 2. 查询数据
            List<OrderAnalysisSummaryVO> dataList = orderAnalysisMapper.querySummary(request);
            log.info("查询到 {} 条订单总表数据", dataList.size());

            // 3. 生成Excel文件
            String fileName = "订单总表_" + LocalDateTime.now().format(TIMESTAMP_FORMATTER) + ".xlsx";

            // 生成本地临时文件
            String tempDir = System.getProperty("java.io.tmpdir");
            String tempFilePath = tempDir + File.separator + fileName;

            // 写入Excel文件
            createOrderSummaryExcel(tempFilePath, dataList);

            log.info("订单总表导出文件生成成功，本地路径: {}", tempFilePath);

            // 4. 上传到OSS
            String ossPath = "orderAnalysis/" + task.getId() + "/" + fileName;
            AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
            String uploadedPath = aliOssHandler.upload(tempFilePath, ServiceConstants.TMS_FEE + "/export/orderAnalysis", ossPath);

            log.info("订单总表导出文件上传完成，OSS路径: {}", uploadedPath);

            // 5. 删除本地临时文件
            File tempFile = new File(tempFilePath);
            if (tempFile.exists()) {
                tempFile.delete();
            }

            builder.targetPath(uploadedPath);
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(fileName);
        } catch (Exception e) {
            log.error("导出订单总表失败, taskId: " + task.getId(), e);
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
     * 创建订单总表Excel文件
     */
    private void createOrderSummaryExcel(String filePath, List<OrderAnalysisSummaryVO> dataList) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("订单总表");

        // 创建字体和样式
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 11);

        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.setFont(headerFont);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        headerStyle.setBorderTop(BorderStyle.THIN);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setBorderLeft(BorderStyle.THIN);
        headerStyle.setBorderRight(BorderStyle.THIN);
        headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setAlignment(HorizontalAlignment.LEFT);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        dataStyle.setBorderTop(BorderStyle.THIN);
        dataStyle.setBorderBottom(BorderStyle.THIN);
        dataStyle.setBorderLeft(BorderStyle.THIN);
        dataStyle.setBorderRight(BorderStyle.THIN);

        // 表头
        Row headerRow = sheet.createRow(0);
        String[] headers = {
                "订单分析ID", "平台订单号", "订单编号", "仓库订单编号", "平台支付日期", "核验日期",
                "平台", "仓库编码", "物流方式", "型号", "邮编", "邮编前缀",
                "运费", "货币代码", "基本费用", "其他费用", "操作费",
                "明细ID", "海外仓SKU", "物品", "数量",
                "内箱毛重", "内箱高度", "内箱宽度", "内箱长度",
                "创建时间", "更新时间"
        };

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // 数据行
        int rowNum = 1;
        for (OrderAnalysisSummaryVO data : dataList) {
            Row row = sheet.createRow(rowNum++);

            int colNum = 0;
            setCellValue(row, colNum++, data.getSourceOrderAnalysisId(), dataStyle);
            setCellValue(row, colNum++, data.getPlatformOrderNo(), dataStyle);
            setCellValue(row, colNum++, data.getOrderCode(), dataStyle);
            setCellValue(row, colNum++, data.getWarehouseOrderCode(), dataStyle);
            setCellValue(row, colNum++, formatDateTime(data.getPlatformPaidDate()), dataStyle);
            setCellValue(row, colNum++, formatDateTime(data.getVerifyDate()), dataStyle);
            setCellValue(row, colNum++, data.getPlatform(), dataStyle);
            setCellValue(row, colNum++, data.getWarehouseCode(), dataStyle);
            setCellValue(row, colNum++, data.getShippingMethod(), dataStyle);
            setCellValue(row, colNum++, data.getModel(), dataStyle);
            setCellValue(row, colNum++, data.getPostalCode(), dataStyle);
            setCellValue(row, colNum++, data.getPostalCodePrefix(), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getPriceShipFee()), dataStyle);
            setCellValue(row, colNum++, data.getPriceCurrencyCode(), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getPriceBasicFee()), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getPriceOtherFee()), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getPriceOperatingFee()), dataStyle);
            setCellValue(row, colNum++, data.getDetailId(), dataStyle);
            setCellValue(row, colNum++, data.getOverseasWarehouseSku(), dataStyle);
            setCellValue(row, colNum++, data.getItem(), dataStyle);
            setCellValue(row, colNum++, data.getQty(), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getInnerBoxGrossWeight()), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getInnerBoxHeight()), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getInnerBoxWide()), dataStyle);
            setCellValue(row, colNum++, formatDecimal(data.getInnerBoxLong()), dataStyle);
            setCellValue(row, colNum++, formatDateTime(data.getCreateTime()), dataStyle);
            setCellValue(row, colNum++, formatDateTime(data.getUpdateTime()), dataStyle);
        }

        // 自动调整列宽
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
            // 限制最大宽度
            int columnWidth = sheet.getColumnWidth(i);
            if (columnWidth > 10000) {
                sheet.setColumnWidth(i, 10000);
            } else if (columnWidth < 2000) {
                sheet.setColumnWidth(i, 2000);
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
    private void setCellValue(Row row, int columnIndex, Object value, CellStyle style) {
        Cell cell = row.createCell(columnIndex);
        if (value == null) {
            cell.setCellValue("");
        } else {
            cell.setCellValue(value.toString());
        }
        cell.setCellStyle(style);
    }

    /**
     * 格式化时间
     */
    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATETIME_FORMATTER) : "";
    }

    /**
     * 格式化小数
     */
    private String formatDecimal(BigDecimal value) {
        return value != null ? value.toString() : "";
    }

    /**
     * 格式化整数
     */
    private String formatDecimal(Integer value) {
        return value != null ? value.toString() : "";
    }
}

