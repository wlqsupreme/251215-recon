package org.bsq.tms.fee.integration.consumer.handler;

import static org.bsq.tms.fee.common.enums.AccrualStatusEnum.PENDING;
import static org.bsq.tms.fee.common.enums.AccrualStatusEnum.SUCCESS;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import com.google.gson.reflect.TypeToken;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.common.utils.GsonUtils;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.AccrualExportRequest;
import org.bsq.tms.fee.modules.accrual.domain.vo.AccrualDetailListVO;
import org.bsq.tms.fee.modules.accrual.service.handler.AccrualDetailEnrichmentHandler;
import org.bsq.tms.fee.modules.accrual.service.handler.AccrualDetailEnrichmentHandler.AccrualDetailMappings;
import org.bsq.tms.fee.modules.accrual.service.FeeAccrualDetailService;
import org.bsq.tms.fee.modules.accrual.service.FeeWaitingAccrualDetailService;
import org.bsq.tms.fee.modules.base.domain.dto.BaseColumnConfigQueryRequest;
import org.bsq.tms.fee.modules.base.domain.vo.TableHeadEntity;
import org.bsq.tms.fee.modules.base.service.IBaseColumnConfigService;
import org.springframework.stereotype.Service;
import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 费用计提导出处理器
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AccrualExportHandler implements ICustomerCommonService {

    int BATCH_SIZE = 1000; // 每页查询1000条数据
    int MAX_PAGE = 1000;
    String FEE_ACCRUAL_REPORT_NAME = "FEE_ACCRUAL_EXPORT"; // 费用计提导出报告名称

    private final FeeAccrualDetailService feeAccrualDetailService;
    private final IBaseColumnConfigService baseColumnConfigService;
    private final AccrualDetailEnrichmentHandler accrualDetailEnrichmentHandler;

    private final FeeWaitingAccrualDetailService feeWaitingAccrualDetailService;
    private final ExcelHandler excelHandler;

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出费用计提数据, taskId: {}", task.getId());

            // 1. 解析参数
            AccrualExportRequest request = GsonUtils.fromJson(task.getParamJson(), new TypeToken<AccrualExportRequest>() {
            }.getType());
            // 2. 获取选中的字段
            List<String> selectedFields = getSelectedExportFields(request);
            // 3. 一次性构建全量映射关系（在分页查询前）
            log.info("开始构建全量映射关系, taskId: {}", task.getId());
            AccrualDetailMappings mappings = accrualDetailEnrichmentHandler.buildMappingsForAll();
            log.info("全量映射关系构建完成, taskId: {}", task.getId());

            // 4. 构造分页查询参数
            boolean isSuccessStatus = CollUtil.isNotEmpty(request.getStatusList())
                && request.getStatusList().contains(SUCCESS.getCode());
            String accrualStatusDesc = isSuccessStatus ? SUCCESS.getDesc() : PENDING.getDesc();

            AtomicInteger pageNo = new AtomicInteger(1);
            Function<AccrualExportRequest, List<AccrualDetailListVO>> pageQueryFunction = qr -> {
                int currentPage = pageNo.getAndIncrement();
                if (currentPage > MAX_PAGE) {
                    log.warn("分页查询超过最大页数限制({}), 终止导出", MAX_PAGE);
                    return new ArrayList<>();
                }
                qr.setPageSize(BATCH_SIZE);

                List<AccrualDetailListVO> records = isSuccessStatus
                    ? feeAccrualDetailService.listDetailForExport(qr)
                    : feeWaitingAccrualDetailService.listDetailForExport(qr);
                if (CollUtil.isEmpty(records)) {
                    return new ArrayList<>();
                }

                // 只填充数据，不再重新构建映射
                accrualDetailEnrichmentHandler.fillDetailData(records, mappings);
                records.forEach(r -> r.setIsAccrual(accrualStatusDesc));
                // 更新游标：按id升序，取最后一条id
                Long lastId = records.get(records.size() - 1).getDetailId();
                qr.setLastId(lastId);
                log.info("游标分页第{}批，写入{}条数据，lastId={}", currentPage, records.size(), lastId);
                return records;
            };

            // 5. 流式写入并上传
            String fileName = "费用计提导出";
            String uploadedPath = excelHandler.generateAndUploadFileByPage(pageQueryFunction, request, AccrualDetailListVO.class, selectedFields, fileName, FeeCommonTaskEnum.FEE_ACCRUAL_EXPORT.getOssModule());
            builder.targetPath(uploadedPath);
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            // fileName 为uploadedPath 截取最后一个File.separator之后的字符串
            fileName = uploadedPath.substring(uploadedPath.lastIndexOf(File.separator) + 1);
            builder.targetFileName(fileName);
        } catch (Exception e) {
            log.error("导出费用计提数据失败, taskId: " + task.getId(), e);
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
    private List<String> getSelectedExportFields(AccrualExportRequest request) {
        // 1. 查询表头配置
        List<TableHeadEntity> allTableHeads = getAllTableHeads();

        // 2. 获取用户勾选的导出字段（英文字段名）
        return baseColumnConfigService.getExportColumnList(allTableHeads, request.getExportColumnList(), false);
    }

    /**
     * 获取所有表头配置
     */
    private List<TableHeadEntity> getAllTableHeads() {
        BaseColumnConfigQueryRequest configRequest = new BaseColumnConfigQueryRequest();
        configRequest.setReportName(FEE_ACCRUAL_REPORT_NAME);
        return baseColumnConfigService.queryAllTableHead(configRequest);
    }


}
