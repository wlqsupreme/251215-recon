package org.bsq.tms.fee.modules.reconciliation.service;

import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconBillNoConfigSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconBillNoRuleDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffThresholdSaveRequest;
import java.util.List;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconBillNoConfigVO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconConfigDetailVO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffThresholdVO;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillImportUserConfig;
import org.jeecg.modules.online.config.exception.BusinessException;

/**
 * 对账配置应用服务
 */
public interface ReconConfigAppService {

    /**
     * 查询默认对账单号配置
     */
    ReconBillNoConfigVO loadDefaultBillNoConfig();

    /**
     * 查询对账单号配置详情（包含默认配置和用户配置）
     */
    ReconConfigDetailVO loadBillNoConfigDetail(Long id);

    /**
     * 查询对账单号配置列表（包含默认配置和用户配置列表）
     */
    ReconConfigDetailVO listBillNoConfig(String vendorCode, List<String> sheetNames);


    List<ReconBillNoRuleDTO> getReconBillNoRuleList(String vendorCode, String sheetName, String configType);

    /**
     * 保存对账单号配置
     */
    Long saveBillNoConfig(ReconBillNoConfigSaveRequest request) throws BusinessException;

    /**
     * 查询默认差异阈值配置
     */
    ReconDiffThresholdVO loadDefaultDiffThresholdConfig();

    /**
     * 查询差异阈值配置详情（包含默认配置和用户配置）
     */
    ReconConfigDetailVO loadDiffThresholdConfigDetail(Long id);

    /**
     * 查询差异阈值配置列表（包含默认配置和用户配置列表）
     */
    ReconConfigDetailVO listDiffThresholdConfig(String vendorCode, List<String> sheetNames);

    /**
     * 保存差异阈值配置
     */
    Long saveDiffThresholdConfig(ReconDiffThresholdSaveRequest request) throws BusinessException;
}


