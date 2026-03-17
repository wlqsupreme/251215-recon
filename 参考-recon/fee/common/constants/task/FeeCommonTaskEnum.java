package org.bsq.tms.fee.common.constants.task;


import org.bsq.tms.common.constants.ServiceConstants;
import org.bsq.tms.common.task.vo.TaskDefinition;
import org.bsq.tms.fee.integration.consumer.MQConstants;

import java.io.File;

import static org.bsq.tms.fee.integration.consumer.MQConstants.*;

public enum FeeCommonTaskEnum {

    /**
     * 价卡管理 -> 仓库价卡
     */
    PRICE_CARD_IMPORT(WAREHOUSE_PRICE_CARD_ROUTING_KEY, "价卡管理 -> 仓库价卡","PRICE_CARD_IMPORT", "新增仓库价卡", 1, "warehousePriceCard"),

    EDIT_PRICE_CARD_IMPORT(WAREHOUSE_PRICE_CARD_ROUTING_KEY, "价卡管理 -> 仓库价卡 -> 编辑","PRICE_CARD_EDIT", "批量上传", 1, "warehousePriceCard"),
    TOB_PRICE_CARD_IMPORT(TOB_PRICE_CARD_ROUTING_KEY, "价卡管理 -> toB尾程价卡","TOB_PRICE_CARD_IMPORT", "新增toB尾程价卡价卡", 1, "2bPriceCard"),

    TOB_EDIT_PRICE_CARD_IMPORT(TOB_PRICE_CARD_ROUTING_KEY, "价卡管理 -> toB尾程价卡 -> 编辑","TOB_PRICE_CARD_IMPORT", "批量上传", 1, "2bPriceCard"),

    PRICE_CARD_EXPORT(WAREHOUSE_PRICE_CARD_EXPORT_ROUTING_KEY, "价卡管理 -> 仓库价卡 -> 导出","PRICE_CARD_EXPORT", "导出仓库价卡", 2, "warehousePriceCard"),
    TOB_PRICE_CARD_EXPORT(TOB_PRICE_CARD_EXPORT_ROUTING_KEY, "价卡管理 -> toB尾程价卡 -> 导出","TOB_PRICE_CARD_EXPORT", "导出toB尾程价卡", 2, "2bPriceCard"),
    TOB_PRICE_CARD_CALCULATE_EXPORT(TOB_PRICE_CARD_EXPORT_CALCULATE_ROUTING_KEY, "价卡管理 -> toB尾程价卡 -> 导出","TOB_PRICE_CARD_CALCULATE_EXPORT", "导出toB尾程价卡试算结果", 2, "2bPriceCard"),

    FEE_MANUAL_ENTRY_IMPORT(MQConstants.FEE_MANUAL_ENTRY_IMPORT_ROUTING_KEY, "费用管理 -> 费用补录", "FEE_MANUAL_ENTRY_IMPORT", "导入费用补录", 1, "manualEntry"),
    FEE_MANUAL_ENTRY_EXPORT(MQConstants.FEE_MANUAL_ENTRY_EXPORT_ROUTING_KEY, "费用管理 -> 费用补录", "FEE_MANUAL_ENTRY_EXPORT", "导出费用补录", 2, "manualEntry"),

    FEE_MAPPING_IMPORT(MQConstants.FEE_MAPPING_IMPORT_ROUTING_KEY, "费用管理 -> 费用映射", "FEE_MAPPING_IMPORT", "导入费用映射", 1, "feeMapping"),
    FEE_MAPPING_EXPORT(MQConstants.FEE_MAPPING_EXPORT_ROUTING_KEY, "费用管理 -> 费用映射", "FEE_MAPPING_EXPORT", "导出费用映射", 2, "feeMapping"),

    STORAGE_BILL_IMPORT(MQConstants.STORAGE_BILL_IMPORT_ROUTING_KEY, "费用管理 -> 仓租账单导入", "STORAGE_BILL_IMPORT", "导入海外仓账单", 1, "storageBill"),
    STORAGE_RENT_IMPORT(MQConstants.STORAGE_RENT_IMPORT_ROUTING_KEY, "费用管理 -> 仓租账单导入", "STORAGE_RENT_IMPORT", "导入海外仓仓租", 1, "storageRent"),
    STORAGE_BILL_IMPORT_CONFIG_EXPORT(MQConstants.STORAGE_BILL_IMPORT_CONFIG_EXPORT_ROUTING_KEY, "费用管理 -> 仓租账单导入配置", "STORAGE_BILL_IMPORT_CONFIG_EXPORT", "导出仓租账单导入配置", 2, "storageBillConfig"),

    FEE_ACCRUAL_EXPORT(MQConstants.FEE_ACCRUAL_EXPORT_ROUTING_KEY, "费用管理 -> 费用计提", "FEE_ACCRUAL_EXPORT", "导出费用计提结果", 2, "feeAccrual"),
    FEE_RECON_EXPORT(MQConstants.FEE_RECON_EXPORT_ROUTING_KEY, "费用管理 -> 账单对账", "FEE_RECON_EXPORT", "导出账单对账结果", 2, "feeRecon"),
    FEE_RECON_DIFF_EXPORT(MQConstants.FEE_RECON_DIFF_EXPORT_ROUTING_KEY, "费用管理 -> 账单对账", "FEE_RECON_DIFF_EXPORT", "导出账单对账差异结果", 2, "feeRecon"),
    FEE_WAITING_ACCRUAL_EXPORT(MQConstants.FEE_WAITING_ACCRUAL_EXPORT_ROUTING_KEY, "费用管理 -> 费用待计提", "FEE_WAITING_ACCRUAL_EXPORT", "导出费用待计提/IMS原始数据", 2, "feeWaitingAccrual"),

    ORDER_ANALYSIS_SUMMARY_EXPORT(MQConstants.ORDER_ANALYSIS_SUMMARY_EXPORT_ROUTING_KEY, "订单分析 -> 订单总表", "ORDER_ANALYSIS_SUMMARY_EXPORT", "导出订单总表", 2, "orderAnalysis"),
    ORDER_FEE_DETAIL_EXPORT(MQConstants.ORDER_FEE_DETAIL_EXPORT_ROUTING_KEY, "订单分析 -> 订单明细费用", "ORDER_FEE_DETAIL_EXPORT", "导出订单明细费用", 2, "orderAnalysis"),
    ORDER_PRICE_ANALYSIS_EXPORT(MQConstants.ORDER_PRICE_ANALYSIS_EXPORT_ROUTING_KEY, "订单分析 -> 订单价格分析", "ORDER_PRICE_ANALYSIS_EXPORT", "导出订单价格分析", 2, "orderPriceAnalysis");
    private final String routingKey;
    /**
     * 任务所属页面标识
     */
    private final String menu;

    /**
     * 任务类型编码
     */
    private final String taskType;

    /**
     * 任务类型名称描述
     */
    private final String taskName;

    /**
     * 操作类型 1:导入 2:导出
     */
    private final int operateType;
    /**
     * OSS业务名称
     */
    private final String ossBusinessName;


    FeeCommonTaskEnum(String routingKey, String menu, String taskType, String taskName, int operateType, String ossBusinessName) {
        this.routingKey = routingKey;
        this.menu = menu;
        this.taskType = taskType;
        this.taskName = taskName;
        this.operateType = operateType;
        this.ossBusinessName = ossBusinessName;
    }

    public String getOssModule() {
        return ServiceConstants.TMS_FEE + File.separator + ossBusinessName + File.separator + (operateType == 1 ? "import" : "export");
    }

    public TaskDefinition build() {
        return new TaskDefinition(MQConstants.EXCHANGE, routingKey, menu, taskType, taskName, operateType);
    }
}
