package org.bsq.tms.fee.common.util;

import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.read.listener.PageReadListener;
import com.bestqi.oss.AliOssHandler;
import com.jeecg.weibo.exception.BusinessException;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.fee.modules.accrual.domain.dto.*;
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardExcelDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.TobPriceCardImportDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardExcelDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardImportDTO;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Excel工具类（使用EasyExcel）
 */
@Slf4j
public class ExcelUtils {

    /**
     * 解析仓库价卡Excel（使用EasyExcel）
     */
    public static List<WarehousePriceCardImportDTO> parseWarehousePriceCardExcel(MultipartFile file) {
        List<WarehousePriceCardImportDTO> result = new ArrayList<>();
        AtomicInteger rowCounter = new AtomicInteger(1); // 从第3行开始（EasyExcel从0开始，跳过表头）

        try {
            // 创建实际数据处理器
            EasyExcelFactory.read(file.getInputStream(), WarehousePriceCardExcelDTO.class, new PageReadListener<WarehousePriceCardExcelDTO>(dataList -> {
                for (WarehousePriceCardExcelDTO excelDTO : dataList) {
                    // 设置行号（Excel行号从1开始，第1行说明，第2行表头，数据从第3行开始）
                    excelDTO.setRowIndex(rowCounter.incrementAndGet());

                    // 转换为ImportDTO
                    WarehousePriceCardImportDTO importDTO = excelDTO.toImportDTO();
                    result.add(importDTO);
                }
            })).sheet().headRowNumber(1).doRead(); // 表头在第2行（索引1）

            log.info("EasyExcel解析完成，共 {} 行数据", result.size());

        } catch (Exception e) {
            log.error("EasyExcel解析失败", e);
            throw new BusinessException("Excel文件解析失败: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 解析仓库价卡Excel（使用EasyExcel）
     */
    @SneakyThrows
    public static List<WarehousePriceCardImportDTO> parseWarehousePriceCardExcel(CommonTaskInfo task) {
        AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
        // 2. 读取OSS文件
        InputStream is = aliOssHandler.downloadInputStream(task.getOriginPath());
        List<WarehousePriceCardImportDTO> result = new ArrayList<>();
        AtomicInteger rowCounter = new AtomicInteger(1); // 从第3行开始（EasyExcel从0开始，跳过表头）

        try {
            EasyExcelFactory.read(is, WarehousePriceCardExcelDTO.class, new PageReadListener<WarehousePriceCardExcelDTO>(dataList -> {
                for (WarehousePriceCardExcelDTO excelDTO : dataList) {
                    // 设置行号（Excel行号从1开始，第1行说明，第2行表头，数据从第3行开始）
                    excelDTO.setRowIndex(rowCounter.incrementAndGet());

                    // 转换为ImportDTO
                    WarehousePriceCardImportDTO importDTO = excelDTO.toImportDTO();
                    result.add(importDTO);
                }
            })).sheet().headRowNumber(1).doRead(); // 表头在第2行（索引1）

            log.info("EasyExcel解析完成，共 {} 行数据", result.size());

        } catch (Exception e) {
            log.error("EasyExcel解析失败", e);
            throw new BusinessException("Excel文件解析失败: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 解析ToB价卡Excel（使用EasyExcel）
     */
    @SneakyThrows
    public static List<TobPriceCardImportDTO> parseTobPriceCardExcel(CommonTaskInfo task) {
        AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
        // 读取OSS文件
        InputStream is = aliOssHandler.downloadInputStream(task.getOriginPath());
        List<TobPriceCardImportDTO> result = new ArrayList<>();
        AtomicInteger rowCounter = new AtomicInteger(1);

        try {
            // 创建实际数据处理器
            PageReadListener<TobPriceCardExcelDTO> dataListener = new PageReadListener<>(dataList -> {
                for (TobPriceCardExcelDTO excelDTO : dataList) {
                    // 设置行号（Excel行号从1开始，第1行表头，数据从第2行开始）
                    excelDTO.setRowIndex(rowCounter.incrementAndGet());

                    // 转换为ImportDTO
                    TobPriceCardImportDTO importDTO = excelDTO.toImportDTO();
                    result.add(importDTO);
                }
            });

            EasyExcelFactory.read(is, TobPriceCardExcelDTO.class, dataListener)
                    .sheet()
                    .headRowNumber(1) // 表头在第1行（索引0）
                    .doRead();

            log.info("ToB价卡Excel解析完成，共 {} 行数据", result.size());

        } catch (Exception e) {
            log.error("ToB价卡Excel解析失败", e);
            throw new BusinessException("Excel文件解析失败: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 解析费用映射Excel（使用EasyExcel）
     *
     * @param task 任务信息
     * @return 费用映射导入数据列表
     */
    @SneakyThrows
    public static List<FeeMappingImportDTO> parseFeeMappingExcel(CommonTaskInfo task) {
        AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
        // 读取OSS文件
        InputStream is = aliOssHandler.downloadInputStream(task.getOriginPath());
        List<FeeMappingImportDTO> result = new ArrayList<>();
        AtomicInteger rowCounter = new AtomicInteger(1);

        try {
            // 创建数据处理器
            PageReadListener<FeeMappingExcelDTO> dataListener = new PageReadListener<>(dataList -> {
                for (FeeMappingExcelDTO excelDTO : dataList) {
                    // 设置行号（Excel行号从1开始，第1行表头，数据从第2行开始）
                    excelDTO.setRowIndex(rowCounter.incrementAndGet());

                    // 转换为ImportDTO
                    FeeMappingImportDTO importDTO = excelDTO.toImportDTO();
                    importDTO.trimAllTextFields();
                    result.add(importDTO);
                }
            });

            EasyExcelFactory.read(is, FeeMappingExcelDTO.class, dataListener)
                    .sheet()
                    .headRowNumber(1) // 表头在第1行（索引0）
                    .doRead();

            log.info("费用映射Excel解析完成，共 {} 行数据", result.size());

        } catch (Exception e) {
            log.error("费用映射Excel解析失败", e);
            throw new BusinessException("Excel文件解析失败: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 解析费用补录Excel（使用EasyExcel）
     *
     * @param request 任务信息
     * @return 费用补录导入数据列表
     */
    @SneakyThrows
    public static List<ManualEntryImportDTO> parseManualEntryExcel(ManualEntryImportRequest request) {
        AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
        // 读取OSS文件
        InputStream is = aliOssHandler.downloadInputStream(request.getOssFilePath());
        List<ManualEntryImportDTO> result = new ArrayList<>();
        AtomicInteger rowCounter = new AtomicInteger(1);

        try {
            // 创建数据处理器
            PageReadListener<ManualEntryExcelDTO> dataListener = new PageReadListener<>(dataList -> {
                for (ManualEntryExcelDTO excelDTO : dataList) {
                    // 设置行号（Excel行号从1开始，第1行表头，数据从第2行开始）
                    excelDTO.setRowIndex(rowCounter.incrementAndGet());

                    // 转换为ImportDTO
                    ManualEntryImportDTO importDTO = excelDTO.toImportDTO();
                    result.add(importDTO);
                }
            });

            EasyExcelFactory.read(is, ManualEntryExcelDTO.class, dataListener)
                    .sheet()
                    .headRowNumber(1) // 表头在第1行（索引0）
                    .doRead();

            log.info("费用补录Excel解析完成，共 {} 行数据", result.size());

        } catch (Exception e) {
            log.error("费用补录Excel解析失败", e);
            throw new BusinessException("Excel文件解析失败: " + e.getMessage(), e);
        }

        return result;
    }

}
