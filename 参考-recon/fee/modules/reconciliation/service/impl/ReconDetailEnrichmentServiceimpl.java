package org.bsq.tms.fee.modules.reconciliation.service.impl;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffDetailVO;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconResultBaseVO;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconDiffDetailMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDetailEnrichmentService;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDiffDetailService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @description: 批量丰富化对账结果实现类
 * @author: Awei
 * @date: 2025/12/22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReconDetailEnrichmentServiceimpl implements ReconDetailEnrichmentService {

    private String perspective;

    private final ReconDiffDetailService reconDiffDetailService;
    private final ReconDiffDetailMapper reconDiffDetailMapper;

    /**
     * 批量丰富化对账结果数据 查询各种映射关系并填充到明细VO中
     *
     * @param resultBaseVo 计提明细VO列表
     */
    @Override
    public void enrichAccrualDetails(List<ReconResultBaseVO> resultBaseVo, String perspective) {
        this.perspective = perspective;
        if (CollUtil.isEmpty(resultBaseVo)) {
            return;
        }

        log.debug("开始丰富化计提明细数据，共{}条记录", resultBaseVo.size());

        // 填充数据到每个明细VO
        fillDetailData(resultBaseVo);

        log.debug("计提明细数据丰富化完成");

    }

    /**
     * 填充明细数据
     */
    private void fillDetailData(List<ReconResultBaseVO> resultBaseVo) {
        // 计算对账单号维度的总差额
        filltotalDiff(resultBaseVo);
        
        // 批量查询差异标记（避免N+1查询）
        List<Long> reconViewIds = resultBaseVo.stream()
                .map(ReconResultBaseVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        
        if (reconViewIds.isEmpty()) {
            // 如果没有ID，直接填充单位信息
            resultBaseVo.forEach(this::fillUnit);
            return;
        }
        
        // 直接调用 Mapper 获取原始数据（包含 diffType 和 tagSource）
        List<ReconDiffDetailVO> allDetails = reconDiffDetailMapper.selectBatchDetailList(
                reconViewIds, this.perspective);
        
        // 按 reconViewId 分组
        Map<Long, List<ReconDiffDetailVO>> groupedByViewId = allDetails.stream()
                .collect(Collectors.groupingBy(ReconDiffDetailVO::getReconViewId));
        
        // 分别构建系统和用户的 nameMap 和 codeMap
        Map<Long, String> diffTypeNameSystemMap = new HashMap<>();
        Map<Long, String> diffTypeNameUserMap = new HashMap<>();
        Map<Long, String> diffTypeCodeSystemMap = new HashMap<>();
        Map<Long, String> diffTypeCodeUserMap = new HashMap<>();
        
        for (Long viewId : reconViewIds) {
            List<ReconDiffDetailVO> details = groupedByViewId.get(viewId);
            if (details == null || details.isEmpty()) {
                diffTypeNameSystemMap.put(viewId, null);
                diffTypeNameUserMap.put(viewId, null);
                diffTypeCodeSystemMap.put(viewId, null);
                diffTypeCodeUserMap.put(viewId, null);
                continue;
            }
            
            // 分离用户打标和系统打标
            List<ReconDiffDetailVO> userTags = details.stream()
                    .filter(vo -> vo.getTagSource() != null && vo.getTagSource() == 1)
                    .collect(Collectors.toList());
            
            List<ReconDiffDetailVO> systemTags = details.stream()
                    .filter(vo -> vo.getTagSource() == null || vo.getTagSource() == 0)
                    .collect(Collectors.toList());
            
            // 处理系统打标
            boolean systemHasCleared = systemTags.stream()
                    .anyMatch(vo -> "CLEARED".equals(vo.getDiffType()));
            
            if (systemHasCleared) {
                diffTypeNameSystemMap.put(viewId, null);
                diffTypeCodeSystemMap.put(viewId, null);
            } else {
                List<String> systemCodeList = systemTags.stream()
                        .map(ReconDiffDetailVO::getDiffType)
                        .filter(Objects::nonNull)
                        .filter(type -> !"CLEARED".equals(type))
                        .distinct()
                        .collect(Collectors.toList());
                
                if (systemCodeList.isEmpty()) {
                    diffTypeNameSystemMap.put(viewId, null);
                    diffTypeCodeSystemMap.put(viewId, null);
                } else {
                    String diffTypeCodeSystem = String.join(",", systemCodeList);
                    diffTypeCodeSystemMap.put(viewId, diffTypeCodeSystem);
                    
                    // 只有代码不为空时才转中文
                    String diffTypeNameSystem = systemCodeList.stream()
                            .map(type -> {
                                DiffType diffType = DiffType.fromCode(type);
                                return diffType.getDesc();
                            })
                            .collect(Collectors.joining(","));
                    diffTypeNameSystemMap.put(viewId, diffTypeNameSystem);
                }
            }
            
            // 处理用户打标（CLEARED 表示用户把所有差异标记都删掉了）
            boolean userHasCleared = userTags.stream()
                    .anyMatch(vo -> "CLEARED".equals(vo.getDiffType()));
            
            if (userHasCleared) {
                // 用户清空了所有差异标记，返回 null
                diffTypeNameUserMap.put(viewId, null);
                diffTypeCodeUserMap.put(viewId, null);
            } else {
                List<String> userCodeList = userTags.stream()
                        .map(ReconDiffDetailVO::getDiffType)
                        .filter(Objects::nonNull)
                        .filter(type -> !"CLEARED".equals(type))
                        .distinct()
                        .collect(Collectors.toList());
                
                if (userCodeList.isEmpty()) {
                    diffTypeNameUserMap.put(viewId, null);
                    diffTypeCodeUserMap.put(viewId, null);
                } else {
                    String diffTypeCodeUser = String.join(",", userCodeList);
                    diffTypeCodeUserMap.put(viewId, diffTypeCodeUser);
                    
                    // 只有代码不为空时才转中文
                    String diffTypeNameUser = userCodeList.stream()
                            .map(type -> {
                                DiffType diffType = DiffType.fromCode(type);
                                return diffType.getDesc();
                            })
                            .collect(Collectors.joining(","));
                    diffTypeNameUserMap.put(viewId, diffTypeNameUser);
                }
            }
        }
        
        // 填充每条记录的差异标记
        for (ReconResultBaseVO detailVO : resultBaseVo) {
            detailVO.setDiffTypeNameSystem(diffTypeNameSystemMap.get(detailVO.getId()));
            detailVO.setDiffTypeNameUser(diffTypeNameUserMap.get(detailVO.getId()));
            detailVO.setDiffTypeCodeSystem(diffTypeCodeSystemMap.get(detailVO.getId()));
            detailVO.setDiffTypeCodeUser(diffTypeCodeUserMap.get(detailVO.getId()));
            fillUnit(detailVO);
        }
    }

    /**
     * 按对账单号汇总计提与账单金额差，并写入每条明细
     *
     * @param resultBaseVo 对账结果列表
     */
    private void filltotalDiff(List<ReconResultBaseVO> resultBaseVo) {
        if (CollUtil.isEmpty(resultBaseVo)) {
            return;
        }
        Map<String, BigDecimal> totalDiffMap = resultBaseVo.stream()
                .filter(detailVO -> detailVO.getReconBillNo() != null && !detailVO.getReconBillNo().isEmpty())
                .collect(Collectors.groupingBy(ReconResultBaseVO::getReconBillNo, Collectors.reducing(
                        BigDecimal.ZERO,
                        detailVO -> {
                            BigDecimal amountAccrual = detailVO.getAmountAccrual() == null ? BigDecimal.ZERO : detailVO.getAmountAccrual();
                            BigDecimal amountBill = detailVO.getAmountBill() == null ? BigDecimal.ZERO : detailVO.getAmountBill();
                            return amountBill.subtract(amountAccrual);
                        },
                        BigDecimal::add
                )));

        resultBaseVo.forEach(detailVO -> {
            String reconBillNo = detailVO.getReconBillNo();
            if (reconBillNo != null && !reconBillNo.isEmpty()) {
                BigDecimal diff = totalDiffMap.get(reconBillNo);
                if (diff != null) {
                    detailVO.setTotalDiff(diff.toPlainString());
                }
            }
        });
    }

    /**
     * 处理账单—单位
     *
     * @param detailVO
     */
    private void fillUnit(ReconResultBaseVO detailVO) {
        // unit来源于lengthUnit、widthUnit、heightUnit。任意一个不为空
        String unit = detailVO.getLengthUnitType();
        if (StrUtil.isBlank(unit)) {
            unit = detailVO.getWidthUnitType();
        }
        if (StrUtil.isBlank(unit)) {
            unit = detailVO.getHeightUnitType();
        }

        String weightUnit = detailVO.getWeightUnitType();
        if (StrUtil.isNotBlank(unit) && StrUtil.isNotBlank(weightUnit)) {
            detailVO.setUnitBill(unit + "/" + weightUnit);
        } else if (StrUtil.isNotBlank(unit)) {
            detailVO.setUnitBill(unit);
        } else if (StrUtil.isNotBlank(weightUnit)) {
            detailVO.setUnitBill(weightUnit);
        }
    }
}
