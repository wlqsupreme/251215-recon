package org.bsq.tms.fee.common.util;

import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.util.DateUtils;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardExcelDTO;
import org.bsq.tms.fee.modules.pricecard.domain.dto.WarehousePriceCardImportDTO;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Excel导出工具类
 */
@Slf4j
public class ExcelExportUtils {

    /**
     * 生成包含错误信息的Excel
     *
     * @param errorDataList 错误数据列表
     * @return Excel文件字节数组
     */
    public static byte[] generateErrorExcel(List<WarehousePriceCardImportDTO> errorDataList) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            // 转换为ExcelDTO格式
            List<WarehousePriceCardExcelDTO> excelDataList = new ArrayList<>();

            for (WarehousePriceCardImportDTO dto : errorDataList) {
                WarehousePriceCardExcelDTO excelDTO = new WarehousePriceCardExcelDTO();

                excelDTO.setRowIndex(dto.getRowIndex());
                excelDTO.setFeeCategory(dto.getFeeCategory());
                excelDTO.setFeeItem(dto.getFeeItem());
                excelDTO.setInboundAttr(dto.getInboundAttr());
                excelDTO.setTransportMode(dto.getTransportMode());
                excelDTO.setInboundMode(dto.getInboundMode());
                excelDTO.setInventoryType(dto.getInventoryType());
                excelDTO.setDeliveryMode(dto.getDeliveryMode());
                excelDTO.setOrderAttr(dto.getOrderAttr());

                // 计费条件和规则（固定3个）
                excelDTO.setBillingCondition1(dto.getBillingCondition1());
                excelDTO.setConditionRule1(dto.getConditionRule1());
                excelDTO.setBillingCondition2(dto.getBillingCondition2());
                excelDTO.setConditionRule2(dto.getConditionRule2());
                excelDTO.setBillingCondition3(dto.getBillingCondition3());
                excelDTO.setConditionRule3(dto.getConditionRule3());

                excelDTO.setChargedAmount1(dto.getChargedAmount1());
                excelDTO.setBillingUnit1(dto.getBillingUnit1());
                excelDTO.setChargedAmount2(dto.getChargedAmount2());
                excelDTO.setBillingUnit2(dto.getBillingUnit2());
                excelDTO.setMaxCharge(dto.getMaxCharge() != null ? dto.getMaxCharge().toString() : "");
                excelDTO.setParticipateAllocation(dto.getParticipateAllocation());

                // 异常信息（用逗号拼接）
                String errorMessage = StringUtils.join(dto.getErrors(), "； ");
                excelDTO.setErrorMessage(errorMessage);

                excelDataList.add(excelDTO);
            }

            // 使用EasyExcel写入
            EasyExcelFactory.write(outputStream, WarehousePriceCardExcelDTO.class)
                    .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                    .sheet("错误数据")
                    .doWrite(excelDataList);

            return outputStream.toByteArray();

        } catch (Exception e) {
            log.error("生成错误Excel失败", e);
            throw new RuntimeException("生成错误Excel失败: " + e.getMessage());
        }
    }

    /**
     * 直接导出包含错误信息的Excel到HttpServletResponse
     *
     * @param errorDataList 错误数据列表
     */
    public static void exportErrorExcel(List<WarehousePriceCardImportDTO> errorDataList) {
        try {
            // 转换为ExcelDTO格式
            List<WarehousePriceCardExcelDTO> excelDataList = new ArrayList<>();

            for (WarehousePriceCardImportDTO dto : errorDataList) {
                WarehousePriceCardExcelDTO excelDTO = new WarehousePriceCardExcelDTO();

                excelDTO.setRowIndex(dto.getRowIndex());
                excelDTO.setFeeCategory(dto.getFeeCategory());
                excelDTO.setFeeItem(dto.getFeeItem());
                excelDTO.setInboundAttr(dto.getInboundAttr());
                excelDTO.setTransportMode(dto.getTransportMode());
                excelDTO.setInboundMode(dto.getInboundMode());
                excelDTO.setInventoryType(dto.getInventoryType());
                excelDTO.setDeliveryMode(dto.getDeliveryMode());
                excelDTO.setOrderAttr(dto.getOrderAttr());

                // 计费条件和规则（固定3个）
                excelDTO.setBillingCondition1(dto.getBillingCondition1());
                excelDTO.setConditionRule1(dto.getConditionRule1());
                excelDTO.setBillingCondition2(dto.getBillingCondition2());
                excelDTO.setConditionRule2(dto.getConditionRule2());
                excelDTO.setBillingCondition3(dto.getBillingCondition3());
                excelDTO.setConditionRule3(dto.getConditionRule3());

                excelDTO.setChargedAmount1(dto.getChargedAmount1());
                excelDTO.setBillingUnit1(dto.getBillingUnit1());
                excelDTO.setChargedAmount2(dto.getChargedAmount2());
                excelDTO.setBillingUnit2(dto.getBillingUnit2());
                excelDTO.setMaxCharge(dto.getMaxCharge() != null ? dto.getMaxCharge().toString() : "");
                excelDTO.setParticipateAllocation(dto.getParticipateAllocation());

                // 异常信息（用逗号拼接）
                String errorMessage = StringUtils.join(dto.getErrors(), "； ");
                excelDTO.setErrorMessage(errorMessage);

                excelDataList.add(excelDTO);
            }

            HttpServletResponse response = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getResponse();
            String current = DateUtils.format(new Date(), "yyyyMMddHHmmss");
            String fileName = "仓库价卡导入错误";
            response.setContentType("application/vnd.ms-excel");
            response.setCharacterEncoding("utf-8");
            response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(fileName + "_" + current, "UTF-8") + ".xlsx");
            EasyExcelFactory.write(response.getOutputStream(), WarehousePriceCardExcelDTO.class).sheet(fileName).doWrite(excelDataList);
        } catch (Exception var5) {
            throw new RuntimeException(var5);
        }
    }
}