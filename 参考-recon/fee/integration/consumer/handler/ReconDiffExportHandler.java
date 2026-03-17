package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.bestqi.oss.AliOssHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.common.util.DateUtils;
import org.bsq.tms.fee.common.util.ExcelHeaderBuilder;
import org.bsq.tms.fee.modules.base.domain.dto.BaseColumnConfigQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.TableHeadEntity;
import org.bsq.tms.fee.modules.base.service.IBaseColumnConfigService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconExportRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconQueryAssembleContext;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconSnapshotQueryRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;
import org.bsq.tms.fee.modules.reconciliation.service.ReconAccrualViewService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconBillViewService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDetailEnrichmentService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconQueryAssembler;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReconDiffExportHandler implements ICustomerCommonService {

    int BATCH_SIZE = 2000; // 每页查询2000条数据
    int MAX_PAGE = 1000;
    String FEE_RECON_REPORT_NAME = "FEE_RECON_EXPORT"; // 与全量导出一致

    private final IBaseColumnConfigService baseColumnConfigService;
    private final ReconAccrualViewService reconAccrualViewService; //对账结果（计提）service
    private final ReconBillViewService reconBillViewService;//对账结果（账单）service
    private final ReconDetailEnrichmentService enrichmentService; //丰富化service
    private final ExcelHandler excelHandler;
    private final ReconQueryAssembler reconQueryAssembler;
    @Autowired
    private AliOssHandler aliOssHandler;
    @Value("${spring.profiles.active:prod}")
    private String profile;

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出对账差异结果数据, taskId: {}", task.getId());
            // 1. 解析参数
            ReconExportRequest request = JSON.parseObject(task.getParamJson(), ReconExportRequest.class);

            // 2. 获取表头配置和选中的字段
            List<TableHeadEntity> allTableHeads = getAllTableHeads();
            List<String> selectedFields = getSelectedExportFields(request, allTableHeads);
            
            // 3. 构建动态表头
            List<List<String>> dynamicHeaders = ExcelHeaderBuilder.buildDynamicHeader(allTableHeads, selectedFields);
            
            // 4. 构造分页查询参数
            ReconSnapshotQueryRequest queryRequest = convertToQueryRequest(request);
            AtomicInteger pageNo = new AtomicInteger(1);
            
            // 5. 构建字段顺序列表（用于数据转换）
            List<String> fieldOrderList = buildFieldOrderList(allTableHeads, selectedFields);
            
            Function<ReconSnapshotQueryRequest, List<List<Object>>> pageQueryFunction = qr -> {
                int currentPage = pageNo.getAndIncrement();
                if (currentPage > MAX_PAGE) {
                    log.warn("分页查询超过最大页数限制({}), 终止导出", MAX_PAGE);
                    return new ArrayList<>();
                }
                qr.setPageSize(BATCH_SIZE);

                List<ReconResultBaseVO> records = ReconPerspective.ACCRUAL.equals(request.getPerspective())
                        ? reconAccrualViewService.listDiffForExport(qr)
                        : reconBillViewService.listDiffForExport(qr);
                if (CollUtil.isEmpty(records)) {
                    return new ArrayList<>();
                }

                // 富化并转换
                enrichmentService.enrichAccrualDetails(records, String.valueOf(request.getPerspective()));
                
                // 转换为 List<List<Object>> 格式
                List<List<Object>> exportDataList = convertToExcelDataList(records, fieldOrderList);
                
                // 更新游标：按id升序，取最后一条id
                Long lastId = records.get(records.size() - 1).getId();
                qr.setLastId(lastId);
                log.info("差异导出游标分页第{}批，写入{}条数据，lastId={}", currentPage, exportDataList.size(), lastId);
                return exportDataList;
            };
            // 6. 流式写入并上传（使用动态表头）
            String fileName = buildFileName(request);
            String uploadedPath = excelHandler.generateAndUploadFileByPageWithDynamicHeader(
                    pageQueryFunction, queryRequest, dynamicHeaders, fileName, 
                    FeeCommonTaskEnum.FEE_RECON_DIFF_EXPORT.getOssModule());
            builder.targetPath(uploadedPath);
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(fileName);

            // 7. 仅在本地环境保存到本地Downloads文件夹（避免在分布式环境下下载到其他主机）
            if ("local".equals(profile)) {
                String userHome = System.getProperty("user.home");
                String downloadsDir = userHome + File.separator + "Downloads";
                // 确保Downloads目录存在
                File dir = new File(downloadsDir);
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                String localPath = downloadsDir + File.separator + fileName;
                try {
                    aliOssHandler.download(uploadedPath, localPath);
                    log.info("文件已保存到本地路径: {}", localPath);
                } catch (Exception e) {
                    log.warn("保存文件到本地失败，OSS路径: {}, 本地路径: {}", uploadedPath, localPath, e);
                }
            } else {
                log.info("非本地环境，跳过本地下载。OSS路径: {}", uploadedPath);
            }

        } catch (Exception e) {
            log.error("导出对账差异结果数据失败, taskId: " + task.getId(), e);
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
     * 获取用户选择的导出字段
     */
    private List<String> getSelectedExportFields(ReconExportRequest request, List<TableHeadEntity> allTableHeads) {
        // 获取用户勾选的导出字段（英文字段名）
        return baseColumnConfigService.getExportColumnList(allTableHeads, request.getExportColumnList(), false);
    }

    /**
     * 构建字段顺序列表（用于数据转换）
     */
    private List<String> buildFieldOrderList(List<TableHeadEntity> allTableHeads, List<String> selectedFields) {
        List<TableHeadEntity> exportHeads;
        if (CollUtil.isNotEmpty(selectedFields)) {
            exportHeads = allTableHeads.stream()
                    .filter(head -> selectedFields.contains(head.getColName()))
                    .collect(java.util.stream.Collectors.toList());
        } else {
            exportHeads = allTableHeads.stream()
                    .filter(head -> head.getHidden() == null || head.getHidden() == 0)
                    .collect(java.util.stream.Collectors.toList());
        }
        
        // 按colOrder排序
        exportHeads.sort((a, b) -> {
            Integer orderA = a.getColOrder() != null ? a.getColOrder() : Integer.MAX_VALUE;
            Integer orderB = b.getColOrder() != null ? b.getColOrder() : Integer.MAX_VALUE;
            return orderA.compareTo(orderB);
        });
        
        return exportHeads.stream()
                .map(TableHeadEntity::getColName)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 将ReconResultBaseVO列表转换为Excel数据格式 List<List<Object>>
     * 按照fieldOrderList的顺序提取字段值
     */
    private List<List<Object>> convertToExcelDataList(List<ReconResultBaseVO> records, List<String> fieldOrderList) {
        List<List<Object>> dataList = new ArrayList<>();
        for (ReconResultBaseVO record : records) {
            List<Object> rowData = new ArrayList<>();
            for (String fieldName : fieldOrderList) {
                // 使用反射获取字段值
                Object value = getFieldValue(record, fieldName);
                rowData.add(value);
            }
            dataList.add(rowData);
        }
        return dataList;
    }

    /**
     * 通过反射获取对象的字段值
     */
    private Object getFieldValue(Object obj, String fieldName) {
        if (obj == null || StringUtils.isBlank(fieldName)) {
            return null;
        }
        try {
            // 先尝试使用BeanUtil（Hutool）
            try {
                return BeanUtil.getFieldValue(obj, fieldName);
            } catch (Exception e) {
                // 如果BeanUtil失败，使用反射
                Class<?> clazz = obj.getClass();
                while (clazz != null && clazz != Object.class) {
                    try {
                        Field field = clazz.getDeclaredField(fieldName);
                        field.setAccessible(true);
                        return field.get(obj);
                    } catch (NoSuchFieldException e1) {
                        clazz = clazz.getSuperclass();
                    }
                }
                log.warn("字段不存在: {}", fieldName);
                return null;
            }
        } catch (Exception e) {
            log.warn("获取字段值失败: {}", fieldName, e);
            return null;
        }
    }

    /**
     * 获取所有表头配置
     */
    private List<TableHeadEntity> getAllTableHeads() {
        BaseColumnConfigQueryRequest configRequest = new BaseColumnConfigQueryRequest();
        configRequest.setReportName(FEE_RECON_REPORT_NAME);
        return baseColumnConfigService.queryAllTableHead(configRequest);
    }

    /**
     * 将ReconExportRequest转换为ReconSnapshotQueryRequest
     */
    private ReconSnapshotQueryRequest convertToQueryRequest(ReconExportRequest request) {
        ReconSnapshotQueryRequest queryRequest = new ReconSnapshotQueryRequest();
        // 处理开始日期：设置为当天的起始时间（00:00:00）
        if (StringUtils.isNotBlank(request.getStartDate())) {
            Date start = DateUtils.getStartOfDay(request.getStartDate());
            request.setStartTime(start);
        }
        // 处理结束日期：设置为当天的最后一刻（23:59:59.999）
        if (StringUtils.isNotBlank(request.getEndDate())) {
            Date end = DateUtils.getEndOfDay(request.getEndDate());
            request.setEndTime(end);
        }
        // 复制相同的字段
        BeanUtils.copyProperties(request, queryRequest);

        // 重新组装 ctx（因为在 submitDiffExportTask 中没有序列化 ctx，避免序列化错误）
        ReconQueryAssembleContext ctx = reconQueryAssembler.assemble(request);
        queryRequest.setCtx(ctx);
        
        // 调试日志：确认 ctx 和供应商编码是否正确传递
        log.info("差异导出筛选条件 - bsqVendorCodes: {}, ecmVendorCodes: {}, warehouseCodes: {}", 
                ctx.getBsqVendorCodes(), 
                ctx.getEcmVendorCodes(),
                ctx.getWarehouseCodes());

        // 设置分页参数（这里会在循环中重新设置）
        queryRequest.setPageNo(1);
        queryRequest.setPageSize(BATCH_SIZE);

        return queryRequest;
    }

    private String buildFileName(ReconExportRequest request) {
        String prefix = ReconPerspective.ACCRUAL.equals(request.getPerspective()) ? "对账差异结果（计提）" : "对账差异结果（对账）";
        return prefix + "导出.xlsx";
    }
}

