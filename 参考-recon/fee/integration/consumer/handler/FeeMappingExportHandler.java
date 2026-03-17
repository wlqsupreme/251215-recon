package org.bsq.tms.fee.integration.consumer.handler;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.handler.ExcelHandler;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingExportDTO;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingExportParam;
import org.bsq.tms.fee.modules.accrual.domain.dto.FeeMappingListQueryParam;
import org.bsq.tms.fee.modules.accrual.domain.vo.FeeMappingListVO;
import org.bsq.tms.fee.modules.accrual.service.IFeeMappingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 费用映射导出处理器
 *
 * @author tms
 * @since 2025-11-18
 */
@Slf4j
@Component
public class FeeMappingExportHandler implements ICustomerCommonService {

    @Resource
    private IFeeMappingService feeMappingService;
    private static final int EXPORT_PAGE_SIZE = 1000;
    @Autowired
    private ExcelHandler excelHandler;

    @Override
    @SneakyThrows
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出费用映射数据, taskId: {}", task.getId());

            // 1. 解析参数
            FeeMappingExportParam exportParam = JSON.parseObject(task.getParamJson(), FeeMappingExportParam.class);

            // 2. 构建查询参数（复用分页查询接口）
            FeeMappingListQueryParam queryParam = new FeeMappingListQueryParam();
            queryParam.setStatus(exportParam.getStatus());
            queryParam.setSpCode(exportParam.getSpCode());
            queryParam.setBsqFeeCodeList(exportParam.getBsqFeeCodeList());
            queryParam.setFinanceCategoryCodeList(exportParam.getFinanceCategoryCodeList());
            queryParam.setSearchCount(false);  // ⚠️ 关键：关闭count查询，提高性能
            queryParam.setPageSize(EXPORT_PAGE_SIZE);

            // 3. 循环查询所有数据
            List<FeeMappingListVO> allData = new ArrayList<>();
            int pageNo = 1;

            while (true) {
                queryParam.setPageNo(pageNo);
                IPage<FeeMappingListVO> page = feeMappingService.pageList(queryParam);

                if (page == null || page.getRecords() == null || page.getRecords().isEmpty()) {
                    break;
                }

                allData.addAll(page.getRecords());
                log.info("费用映射导出进度：已查询第{}页，本页{}条，累计{}条",
                        pageNo, page.getRecords().size(), allData.size());

                pageNo++;
            }
            log.info("费用映射数据查询完成，共{}条", allData.size());
            // 4. 转换为 ExportDTO
            List<FeeMappingExportDTO> exportDTOList = convertToExportDTO(allData);
            log.info("转换为Export DTO完成，共 {} 条记录", exportDTOList.size());

            String ossUrl = excelHandler.generateAndUploadFile(exportDTOList, FeeMappingExportDTO.class, "费用映射导出", FeeCommonTaskEnum.FEE_MAPPING_EXPORT.getOssModule());
            // 8. 设置成功状态
            builder.targetPath(ossUrl);
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(ossUrl.substring(ossUrl.lastIndexOf(File.separator) + 1));
        } catch (Exception e) {
            log.error("导出费用映射失败, taskId: " + task.getId(), e);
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
     * 将 FeeMappingListVO 转换为 FeeMappingExportDTO
     * 
     * @param voList VO列表（已包含服务商名称和分类名称）
     * @return Export DTO列表
     */
    private List<FeeMappingExportDTO> convertToExportDTO(List<FeeMappingListVO> voList) {
        List<FeeMappingExportDTO> exportDTOList = new ArrayList<>();
        
        for (FeeMappingListVO vo : voList) {
            FeeMappingExportDTO dto = new FeeMappingExportDTO();
            
            // 直接使用VO中已经查询好的名称（不是code）
            dto.setSpName(vo.getSpName() != null ? vo.getSpName() : "");
            dto.setChargeItem(vo.getChargeItem() != null ? vo.getChargeItem() : "");
            dto.setFeeType(vo.getFeeType() != null ? vo.getFeeType() : "");
            dto.setFeeName(vo.getFeeName() != null ? vo.getFeeName() : "");
            dto.setUnit(vo.getUnit() != null ? vo.getUnit() : "");
            dto.setBsqFeeLevel1Name(vo.getBsqFeeLevel1Name() != null ? vo.getBsqFeeLevel1Name() : "");
            dto.setBsqFeeLevel2Name(vo.getBsqFeeLevel2Name() != null ? vo.getBsqFeeLevel2Name() : "");
            dto.setBsqFeeMinDimensionName(vo.getBsqFeeMinDimensionName() != null ? vo.getBsqFeeMinDimensionName() : "");
            dto.setFinanceCategoryName(vo.getFinanceCategoryName() != null ? vo.getFinanceCategoryName() : "");
            
            exportDTOList.add(dto);
        }
        
        return exportDTOList;
    }
}

