package org.bsq.tms.fee.modules.reconciliation.service.impl;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.bsq.tms.common.service.IOperationLogSaveService;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconCompareDTO;
import org.bsq.tms.fee.modules.reconciliation.domain.dto.ReconDiffFlagSaveRequest;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.ReconPerspective;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffDetailVO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.StorageBillImportConfigDownloadVO;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconDiffDetailMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDiffDetailService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDiffFlagService;
import org.jeecg.bestqi.UserContext;
import org.jeecg.bestqi.dict.DictHandler;
import org.jeecg.common.system.vo.DictModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

import static org.bsq.tms.fee.common.enums.BusinessLogTypeEnum.*;

/**
 * 对账差异标记服务实现（落库）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReconDiffFlagServiceImpl implements ReconDiffFlagService {

    private final ReconDiffDetailMapper reconDiffDetailMapper;
    private final ReconDiffDetailService reconDiffDetailService;
    private final DictHandler dictHandler;
    private final IOperationLogSaveService operationLogSaveService;

    private final static String RECON_DIFF_TYPE = "recon_diff_type";

    @Override
    public StorageBillImportConfigDownloadVO.ReconDiffFlagVO getDiffFlag(ReconPerspective perspective, Long id) {
        // 使用新的优先级查询方法（从 recon_diff_detail 表查询）
        List<ReconDiffDetailVO> details = reconDiffDetailService.selectDetailListWithPriority(
                id, perspective.name());  // perspective.name() 返回 "BILL" 或 "ACCRUAL"

        if (details == null || details.isEmpty()) {
            return null;  // 记录不存在
        }

        // 检查是否是CLEARED（只包含CLEARED且只有一条）
        boolean isCleared = details.size() == 1 && "CLEARED".equals(details.get(0).getDiffType());

        if (isCleared) {
            // CLEARED 返回null给前端（表示已清空）
            return new StorageBillImportConfigDownloadVO.ReconDiffFlagVO(perspective, id, null);
        }

        // 转换为中文描述并拼接
        List<String> diffTypeNames = details.stream()
                .map(ReconDiffDetailVO::getDiffType)
                .filter(Objects::nonNull)
                .filter(type -> !"CLEARED".equals(type))  // 再次过滤CLEARED（理论上不会到这里）
                .map(type -> {
                    DiffType diffType = DiffType.fromCode(type);
                    return diffType.getDesc();  // 获取中文描述
                })
                .distinct()
                .collect(Collectors.toList());

        String diffFlagName = String.join(",", diffTypeNames);
        return new StorageBillImportConfigDownloadVO.ReconDiffFlagVO(perspective, id, diffFlagName);
    }

    @Override
    @Transactional(timeout = 30, rollbackFor = Exception.class)
    public void saveDiffFlag(ReconDiffFlagSaveRequest request) {
        String newDiffFlag = request.diffFlag();

        // 1. 输入验证并转换为英文code（支持中文和英文）
        String normalizedDiffFlag = normalizeAndValidateDiffFlag(newDiffFlag);

        // 2. 查询旧值（用于结构化日志）
        List<ReconDiffDetailVO> oldDetails = reconDiffDetailService.selectDetailListWithPriority(
                request.id(), request.perspective().name());
        String oldDiffFlag = buildDiffFlagString(oldDetails);

        // 3. 结构化日志（记录原始输入和转换后的code）
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("op", "修改对账差异标记");
        payload.put("perspective", request.perspective());
        payload.put("id", request.id());
        payload.put("oldDiffFlag", oldDiffFlag);
        payload.put("newDiffFlag", newDiffFlag);  // 原始输入
        payload.put("normalizedDiffFlag", normalizedDiffFlag);  // 转换后的英文code
        String requestJson = JSON.toJSONString(payload);
        log.info("修改对账差异标记 userId:{} request:{}", UserContext.getCurrentFeiShuUserId(), requestJson);

        //获取字典值
        List<DictModel> dictModels = dictHandler.queryDictItemsByCode(RECON_DIFF_TYPE);
        //修改前的差异标记
        List<ReconDiffDetailVO> oldVos = reconDiffDetailService.selectDetailListWithPriority(request.id(), request.perspective().name());
        Set<String> oldDiffNames = oldVos.stream()
                .filter(vo -> vo.getTagSource() != null && vo.getTagSource() == 1)  // 只取tagSource为1的记录
                .map(ReconDiffDetailVO::getDiffType)
                .filter(Objects::nonNull)

                .map(diffType -> dictModels.stream()
                        .filter(dict -> diffType.equals(dict.getValue()))
                        .findFirst()
                        .map(DictModel::getText)
                        .orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        ReconCompareDTO beforeDto = new ReconCompareDTO();
        beforeDto.setReconBillViewId(request.id());
        beforeDto.setUserDiffFlagName(StringUtils.join(oldDiffNames, ','));
        // 4. 业务逻辑处理（使用转换后的英文code）
        // null 或空字符串都视为清空操作
        if (normalizedDiffFlag == null || normalizedDiffFlag.isEmpty()) {
            // 情况1：清空操作（包括 null 和空字符串）
            handleClearOperation(request);
        } else {
            // 情况2：正常设置
            handleNormalOperation(request, normalizedDiffFlag);
        }
        //修改后的差异标记
        List<ReconDiffDetailVO> newVos = reconDiffDetailService.selectDetailListWithPriority(request.id(), request.perspective().name());
        Set<String> newDiffNames = newVos.stream()
                .filter(vo -> vo.getTagSource() != null && vo.getTagSource() == 1)
                .map(ReconDiffDetailVO::getDiffType)
                .filter(Objects::nonNull)
                .map(diffType -> dictModels.stream()
                        .filter(dict -> diffType.equals(dict.getValue()))
                        .findFirst()
                        .map(DictModel::getText)
                        .orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        ReconCompareDTO afterDto = new ReconCompareDTO();
        afterDto.setReconBillViewId(request.id());
        afterDto.setUserDiffFlagName(StringUtils.join(newDiffNames, ','));
        //更新日志
        if (request.perspective().equals(ReconPerspective.BILL)) {
            operationLogSaveService.saveOperationLog(RECONCILIATION_BILL.getCode(),
                    request.id(),
                    "账单对账-更新差异标记",
                    beforeDto,
                    afterDto);
        } else {
            operationLogSaveService.saveOperationLog(RECONCILIATION_ACCRUAL.getCode(),
                    request.id(),
                    "计提对账-更新差异标记",
                    beforeDto,
                    afterDto);
        }
    }

    /**
     * 验证输入并转换为英文code
     * 支持前端传入中文或英文，统一转换为英文code
     *
     * @param diffFlag 前端传入的差异标记（可能是中文或英文，逗号分隔）
     * @return 转换后的英文code列表（逗号分隔）
     */
    private String normalizeAndValidateDiffFlag(String diffFlag) {
        if (diffFlag == null || diffFlag.trim().isEmpty()) {
            return diffFlag;  // 空字符串直接返回
        }

        String[] parts = diffFlag.split(",");
        List<String> normalizedCodes = new ArrayList<>();

        for (String part : parts) {
            part = part.trim();
            if (part.isEmpty()) {
                continue;
            }

            // 尝试通过code查找
            DiffType type = DiffType.fromCode(part);

            // 如果通过code找不到（返回NORMAL），尝试通过中文描述查找
            if (type == null || (type == DiffType.NORMAL && !"NORMAL".equals(part))) {
                type = findDiffTypeByDesc(part);
            }

            // 验证是否找到且不是CLEARED
            if (type == null || type == DiffType.CLEARED) {
                log.error("差异标记验证失败：无效的diff_type（中文或英文）: {}, userId: {}",
                        part, UserContext.getCurrentFeiShuUserId());
                throw new IllegalArgumentException("无效的差异类型: " + part);
            }

            // 转换为英文code
            normalizedCodes.add(type.getCode());
        }

        return String.join(",", normalizedCodes);
    }

    /**
     * 通过中文描述查找DiffType枚举
     */
    private DiffType findDiffTypeByDesc(String desc) {
        for (DiffType type : DiffType.values()) {
            if (type.getDesc().equals(desc)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 构建差异标记字符串（用于日志）
     */
    private String buildDiffFlagString(List<ReconDiffDetailVO> details) {
        if (details == null || details.isEmpty()) {
            return "";
        }
        boolean isCleared = details.size() == 1 && "CLEARED".equals(details.get(0).getDiffType());
        if (isCleared) {
            return "";  // CLEARED显示为空
        }
        return details.stream()
                .map(ReconDiffDetailVO::getDiffType)
                .filter(Objects::nonNull)
                .filter(type -> !"CLEARED".equals(type))
                .map(type -> DiffType.fromCode(type).getDesc())
                .distinct()
                .collect(Collectors.joining(","));
    }

    /**
     * 处理清空操作
     * 逻辑：先查询是否存在CLEARED记录（包括已逻辑删除的），再删除所有用户打标记录，最后恢复或插入CLEARED记录
     * 这样可以反复启用同一条CLEARED记录，而不是每次都新增
     */
    private void handleClearOperation(ReconDiffFlagSaveRequest request) {
        Long reconViewId = request.id();
        String perspective = request.perspective().name();  // 大写：BILL/ACCRUAL
        String userId = UserContext.getCurrentFeiShuUserId();
        Date now = new Date();

        // 1. 先查询是否存在 CLEARED 记录（包括已逻辑删除的记录）
        ReconDiffDetail existingCleared = reconDiffDetailMapper.selectByViewIdAndDiffTypeIncludeDeleted(
                reconViewId, perspective, "CLEARED");

        // 2. 逻辑删除所有 tag_source=1 的记录（包括CLEARED）
        reconDiffDetailMapper.deleteUserTags(reconViewId, perspective);

        // 3. 如果之前存在 CLEARED 记录，恢复它；否则插入新记录
        if (existingCleared != null) {
            // 存在：恢复记录（is_deleted=0, tag_source=1）
            existingCleared.setIsDeleted(0);
            existingCleared.setTagSource(1);
            existingCleared.setUpdatedBy(userId);
            existingCleared.setUpdatedTime(now);
            reconDiffDetailMapper.updateById(existingCleared);
        } else {
            // 不存在：插入新记录
            ReconDiffDetail clearedRecord = new ReconDiffDetail();
            clearedRecord.setReconViewId(reconViewId);
            clearedRecord.setPerspective(perspective);
            clearedRecord.setDiffType("CLEARED");
            clearedRecord.setTagSource(1);  // 用户打标
            clearedRecord.setIsDeleted(0);
            clearedRecord.setCreatedBy(userId);
            clearedRecord.setCreatedTime(now);
            clearedRecord.setUpdatedBy(userId);
            clearedRecord.setUpdatedTime(now);
            // 其他字段（storage_bill_wide_id、fee_accrual_detail_id等）为 NULL
            reconDiffDetailMapper.insert(clearedRecord);
        }
    }

    /**
     * 处理正常设置操作
     * 逻辑：先查询是否存在用户打标的记录（包括已逻辑删除的），再删除所有用户打标记录，最后恢复或新增记录
     * 这样可以反复启用同一条记录，而不是每次都新增
     */
    private void handleNormalOperation(ReconDiffFlagSaveRequest request, String newDiffFlag) {
        Long reconViewId = request.id();
        String perspective = request.perspective().name();  // 大写：BILL/ACCRUAL
        String userId = UserContext.getCurrentFeiShuUserId();
        Date now = new Date();

        // 1. 先检查是否存在 CLEARED 记录（tag_source=1 AND is_deleted=0）
        ReconDiffDetail existingCleared = reconDiffDetailMapper.selectByViewIdAndDiffType(
                reconViewId, perspective, "CLEARED");
        if (existingCleared != null && existingCleared.getTagSource() == 1 && existingCleared.getIsDeleted() == 0) {
            // 存在CLEARED记录：逻辑删除它（is_deleted=1）
            existingCleared.setIsDeleted(1);
            existingCleared.setUpdatedBy(userId);
            existingCleared.setUpdatedTime(now);
            reconDiffDetailMapper.updateById(existingCleared);
        }

        // 2. 先查询每个 diff_type 是否存在 tag_source=1 的记录（包括已逻辑删除的）
        String[] codes = newDiffFlag.split(",");
        List<ReconDiffDetail> existingUserTags = new ArrayList<>();
        for (String code : codes) {
            code = code.trim();
            if (code.isEmpty()) {
                continue;
            }
            ReconDiffDetail existing = reconDiffDetailMapper.selectUserTagByViewIdAndDiffTypeIncludeDeleted(
                    reconViewId, perspective, code);
            if (existing != null) {
                existingUserTags.add(existing);
            }
        }

        // 3. 逻辑删除所有 tag_source=1 的记录（清除旧的用户打标）
        reconDiffDetailMapper.deleteUserTags(reconViewId, perspective);

        // 4. 对每个输入的 diff_type 进行处理：恢复已存在的记录或新增记录
        for (String code : codes) {
            final String finalCode = code.trim();  // 使用final变量，供lambda表达式使用
            if (finalCode.isEmpty()) {
                continue;
            }

            // 查找是否在之前查询到的记录中
            ReconDiffDetail existingUserTag = existingUserTags.stream()
                    .filter(tag -> finalCode.equals(tag.getDiffType()))
                    .findFirst()
                    .orElse(null);

            if (existingUserTag != null) {
                // 存在 tag_source=1 的记录：恢复 is_deleted=0（不需要改 tag_source，因为已经是1了）
                existingUserTag.setIsDeleted(0);
                existingUserTag.setUpdatedBy(userId);
                existingUserTag.setUpdatedTime(now);
                reconDiffDetailMapper.updateById(existingUserTag);
            } else {
                // 不存在 tag_source=1 的记录：新增记录
                ReconDiffDetail newRecord = new ReconDiffDetail();
                newRecord.setReconViewId(reconViewId);
                newRecord.setPerspective(perspective);
                newRecord.setDiffType(finalCode);
                newRecord.setTagSource(1);  // 用户打标
                newRecord.setIsDeleted(0);
                newRecord.setCreatedBy(userId);
                newRecord.setCreatedTime(now);
                newRecord.setUpdatedBy(userId);
                newRecord.setUpdatedTime(now);
                // 其他字段（storage_bill_wide_id、fee_accrual_detail_id等）为 NULL
                reconDiffDetailMapper.insert(newRecord);
            }
        }
    }
}


