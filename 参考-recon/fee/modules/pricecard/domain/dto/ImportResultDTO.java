package org.bsq.tms.fee.modules.pricecard.domain.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入结果DTO
 */
@Data
public class ImportResultDTO {
    
    /**
     * 总行数
     */
    private int totalRows;
    
    /**
     * 成功行数
     */
    private int successRows;
    
    /**
     * 失败行数
     */
    private int failRows;
    
    /**
     * 错误详情列表
     */
    private List<ImportErrorDetail> errorDetails = new ArrayList<>();
    
    /**
     * 错误Excel文件URL（OSS地址）
     */
    private String errorFileUrl;
    
    /**
     * 错误Excel文件名
     */
    private String errorFileName;
    
    /**
     * 添加错误详情
     */
    public void addErrorDetail(int rowIndex, List<String> errors) {
        ImportErrorDetail detail = new ImportErrorDetail();
        detail.setRowIndex(rowIndex);
        detail.setErrors(errors);
        this.errorDetails.add(detail);
    }
    
    /**
     * 导入错误详情
     */
    @Data
    public static class ImportErrorDetail {
        /**
         * 行号
         */
        private int rowIndex;
        
        /**
         * 错误信息列表（逗号分隔）
         */
        private List<String> errors;
        
        /**
         * 获取错误信息字符串（逗号拼接）
         */
        public String getErrorMessage() {
            return errors != null ? String.join(", ", errors) : "";
        }
    }
}

