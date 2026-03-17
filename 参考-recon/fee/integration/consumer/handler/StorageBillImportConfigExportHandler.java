package org.bsq.tms.fee.integration.consumer.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.fastjson.JSON;
import com.bestqi.oss.AliOssHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.constants.TaskStatusEnum;
import org.bsq.tms.common.service.ICustomerCommonService;
import org.bsq.tms.common.task.entity.CommonTaskInfo;
import org.bsq.tms.common.task.vo.TaskResultVO;
import org.bsq.tms.fee.common.constants.task.FeeCommonTaskEnum;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportConfigExportParam;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportConfigDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportUserConfigVO;
import org.bsq.tms.fee.modules.accrual.service.StorageBillImportConfigAppService;
import org.jeecg.common.util.SpringContextUtils;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 仓租/账单导入配置导出处理器
 *
 * @author tms
 */
@Slf4j
@Component
public class StorageBillImportConfigExportHandler implements ICustomerCommonService {

    @Resource
    private StorageBillImportConfigAppService storageBillImportConfigAppService;

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    public TaskResultVO invoke(CommonTaskInfo task) {
        TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
        try {
            log.info("开始导出仓租/账单导入配置数据, taskId: {}", task.getId());

            // 1. 解析参数
            StorageBillImportConfigExportParam param = JSON.parseObject(task.getParamJson(), StorageBillImportConfigExportParam.class);
            if (param == null || param.getConfigType() == null) {
                throw new RuntimeException("导出参数解析失败");
            }

            // 2. 查询配置数据
            StorageBillImportConfigDetailVO configDetail = storageBillImportConfigAppService.loadUserConfigDetailList(
                    param.getConfigType(),
                    param.getVendorCodes(),
                    param.getSheetNames()
            );

            StorageBillImportUserConfigVO defaultConfig = configDetail.getDefaultConfig();
            List<StorageBillImportUserConfigVO> userConfigs = configDetail.getUserConfigs();

            if (defaultConfig == null || CollUtil.isEmpty(defaultConfig.getConfigItems())) {
                throw new RuntimeException("默认配置不存在或为空");
            }

            // 3. 生成Excel文件
            String configTypeName = param.getConfigType().getCode().equals("BILL") ? "账单" : "仓租";
            String fileName = String.format("仓租账单导入配置导出_%s_%s.xlsx",
                    configTypeName, LocalDateTime.now().format(TIMESTAMP_FORMATTER));
            
            String tempDir = System.getProperty("java.io.tmpdir");
            String tempFilePath = tempDir + File.separator + fileName;

            // 4. 使用EasyExcel创建Excel文件
            // 获取表头列表（displayName）
            List<String> headerList = buildHeaderList(defaultConfig);
            // 构建数据列表（每行是一个List<Object>）
            List<List<Object>> dataList = buildExportDataList(defaultConfig, userConfigs);
            
            // 使用EasyExcel写入文件（动态表头）
            EasyExcelFactory.write(tempFilePath)
                    .head(buildDynamicHead(headerList))
                    .sheet("配置导出")
                    .doWrite(dataList);

            log.info("仓租/账单导入配置导出文件生成成功，本地路径: {}", tempFilePath);

            // 5. 上传到OSS
            AliOssHandler aliOssHandler = SpringContextUtils.getBean(AliOssHandler.class);
            String uploadedPath = aliOssHandler.upload(
                    tempFilePath,
                    FeeCommonTaskEnum.STORAGE_BILL_IMPORT_CONFIG_EXPORT.getOssModule(),
                    fileName);

            log.info("仓租/账单导入配置导出文件上传完成，OSS路径: {}", uploadedPath);

            // 6. 删除本地临时文件
            FileUtil.del(tempFilePath);

            // 7. 设置成功状态
            builder.targetPath(uploadedPath);
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            builder.targetFileName(fileName);

        } catch (Exception e) {
            log.error("导出仓租/账单导入配置失败, taskId: " + task.getId(), e);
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
     * 构建表头列表（displayName）
     */
    private List<String> buildHeaderList(StorageBillImportUserConfigVO defaultConfig) {
        List<String> headerList = new ArrayList<>();
        List<StorageBillImportUserConfigItemSaveRequest> defaultItems = defaultConfig.getConfigItems();
        
        if (CollUtil.isNotEmpty(defaultItems)) {
            for (StorageBillImportUserConfigItemSaveRequest item : defaultItems) {
                String displayName = StringUtils.isNotBlank(item.getDisplayName()) 
                        ? item.getDisplayName() 
                        : (StringUtils.isNotBlank(item.getDbField()) ? item.getDbField() : "");
                headerList.add(displayName);
            }
        }
        
        return headerList;
    }

    /**
     * 构建动态表头（EasyExcel格式）
     * EasyExcel动态表头需要List<List<String>>格式，每个内层List代表一行表头
     */
    private List<List<String>> buildDynamicHead(List<String> headerList) {
        List<List<String>> head = new ArrayList<>();
        for (String header : headerList) {
            List<String> headColumn = new ArrayList<>();
            headColumn.add(header);
            head.add(headColumn);
        }
        return head;
    }

    /**
     * 构建导出数据列表（EasyExcel格式：List<List<Object>>）
     * 第一行是默认配置的vendorHeaderList，其他行是用户配置的vendorHeaderList
     */
    private List<List<Object>> buildExportDataList(
            StorageBillImportUserConfigVO defaultConfig,
            List<StorageBillImportUserConfigVO> userConfigs) {
        
        List<List<Object>> dataList = new ArrayList<>();
        List<StorageBillImportUserConfigItemSaveRequest> defaultItems = defaultConfig.getConfigItems();
        
        if (CollUtil.isEmpty(defaultItems)) {
            return dataList;
        }

        // 添加默认配置行（如果有vendorHeaderList）
        List<Object> defaultRow = new ArrayList<>();
        boolean hasDefaultData = false; // 标记是否有非空的默认配置数据
        for (StorageBillImportUserConfigItemSaveRequest item : defaultItems) {
            String vendorHeaders = "";
            if (CollUtil.isNotEmpty(item.getVendorHeaderList())) {
                vendorHeaders = String.join(",", item.getVendorHeaderList());
                hasDefaultData = true;
            }
            defaultRow.add(vendorHeaders);
        }
        // 只有当默认配置行至少有一个非空值时，才添加到数据列表
        if (hasDefaultData) {
            dataList.add(defaultRow);
        }

        // 添加用户配置行
        if (CollUtil.isNotEmpty(userConfigs)) {
            for (StorageBillImportUserConfigVO userConfig : userConfigs) {
                List<StorageBillImportUserConfigItemSaveRequest> userItems = userConfig.getConfigItems();
                if (CollUtil.isEmpty(userItems)) {
                    continue;
                }

                List<Object> userRow = new ArrayList<>();
                
                // 根据默认配置项的dbField匹配用户配置项
                for (StorageBillImportUserConfigItemSaveRequest defaultItem : defaultItems) {
                    String dbField = defaultItem.getDbField();
                    String vendorHeaders = "";
                    
                    // 查找对应的用户配置项
                    StorageBillImportUserConfigItemSaveRequest matchedItem = userItems.stream()
                            .filter(item -> dbField.equals(item.getDbField()))
                            .findFirst()
                            .orElse(null);
                    
                    if (matchedItem != null && CollUtil.isNotEmpty(matchedItem.getVendorHeaderList())) {
                        vendorHeaders = String.join(",", matchedItem.getVendorHeaderList());
                    }
                    
                    userRow.add(vendorHeaders);
                }
                
                dataList.add(userRow);
            }
        }

        return dataList;
    }
}

