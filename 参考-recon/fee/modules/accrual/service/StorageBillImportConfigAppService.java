package org.bsq.tms.fee.modules.accrual.service;

import java.util.List;

import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportConfigExportParam;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigItemSaveRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageBillImportUserConfigSaveRequest;
import org.bsq.tms.fee.common.enums.StorageBillImportEnums;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportConfigDetailVO;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageVendorConvertRequest;
import org.bsq.tms.fee.modules.accrual.domain.dto.StorageVendorConvertResult;
import org.bsq.tms.fee.modules.accrual.domain.vo.StorageBillImportUserConfigVO;
import org.jeecg.modules.online.config.exception.BusinessException;

/**
 * 仓租/账单导入配置应用服务
 */
public interface StorageBillImportConfigAppService {

    /**
     * 默认配置
     */
    List<StorageBillImportUserConfigItemSaveRequest> loadDefaultConfig(StorageBillImportEnums.Type configType);

    /**
     * 默认配置详情
     */
    StorageBillImportUserConfigVO loadDefaultConfigDetail(StorageBillImportEnums.Type configType);

    /**
     * 查询用户配置详情（包含默认配置与匹配列表）
     */
    StorageBillImportConfigDetailVO loadUserConfigDetailList(StorageBillImportEnums.Type configType,
                                                            List<String> vendorCodes,
                                                            List<String> sheetNames);

    /**
     * 查询单条用户配置详情
     */
    StorageBillImportConfigDetailVO loadUserConfigDetail(Long configId);

    /**
     * 保存用户配置
     */
    Long saveUserConfig(StorageBillImportUserConfigSaveRequest request) throws BusinessException;

    /**
     * 配置导出
     */
    Long export(StorageBillImportConfigExportParam request);

    /**
     * 查询所有不重复的sheet名称
     */
    List<String> listAllSheetNames(StorageBillImportEnums.Type configType);

    /**
     * 服务商数据转换（易仓 -> 倍思奇）
     */
    StorageVendorConvertResult convertVendor(StorageVendorConvertRequest request);
}

