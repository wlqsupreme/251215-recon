package org.bsq.tms.fee.common.exception;

/**
 * 试算数据保存异常
 * 
 * @author AI Assistant
 * @date 2025-10-23
 */
public class TrialDataSaveException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 失败的记录数
     */
    private Integer failCount;

    /**
     * 异常数据详情
     */
    private String dataDetail;

    public TrialDataSaveException(String message) {
        super(message);
    }

    public TrialDataSaveException(String message, Throwable cause) {
        super(message, cause);
    }

    public TrialDataSaveException(String message, String batchNo, Integer failCount) {
        super(message);
        this.batchNo = batchNo;
        this.failCount = failCount;
    }

    public TrialDataSaveException(String message, String batchNo, Integer failCount, Throwable cause) {
        super(message, cause);
        this.batchNo = batchNo;
        this.failCount = failCount;
    }

    /**
     * 获取详细的错误信息
     */
    public String getDetailMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("【试算数据保存异常】\n");
        sb.append("错误消息: ").append(getMessage()).append("\n");
        if (batchNo != null) {
            sb.append("批次号: ").append(batchNo).append("\n");
        }
        if (failCount != null) {
            sb.append("失败记录数: ").append(failCount).append("\n");
        }
        if (dataDetail != null) {
            sb.append("数据详情: ").append(dataDetail).append("\n");
        }
        if (getCause() != null) {
            sb.append("原因: ").append(getCause().getMessage()).append("\n");
        }
        return sb.toString();
    }

    // Getters and Setters
    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public Integer getFailCount() {
        return failCount;
    }

    public void setFailCount(Integer failCount) {
        this.failCount = failCount;
    }

    public String getDataDetail() {
        return dataDetail;
    }

    public void setDataDetail(String dataDetail) {
        this.dataDetail = dataDetail;
    }
}

