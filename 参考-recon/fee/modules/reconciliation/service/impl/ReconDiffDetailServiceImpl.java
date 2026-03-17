package org.bsq.tms.fee.modules.reconciliation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconDiffDetail;
import org.bsq.tms.fee.modules.reconciliation.domain.vo.ReconDiffDetailVO;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconDiffDetailMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconDiffDetailService;
import org.springframework.stereotype.Service;

import org.bsq.tms.fee.modules.reconciliation.domain.enums.DiffType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Objects;

/**
 * @author linyinghao
 * @description 针对表【recon_diff_detail(对账差异明细)】的数据库操作Service实现
 * @createDate 2025-12-11 20:12:17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReconDiffDetailServiceImpl extends ServiceImpl<ReconDiffDetailMapper, ReconDiffDetail>
        implements ReconDiffDetailService {

    @Override
    public List<ReconDiffDetailVO> selectDetailList(Long reconViewId, String perspective) {
        LambdaQueryWrapper<ReconDiffDetail> lambdaQuery = new LambdaQueryWrapper<>();
        lambdaQuery.select(ReconDiffDetail::getId, ReconDiffDetail::getDiffType, ReconDiffDetail::getTagSource);
        lambdaQuery.eq(ReconDiffDetail::getReconViewId, reconViewId)
                .eq(ReconDiffDetail::getPerspective, perspective);
        List<ReconDiffDetail> result = this.list(lambdaQuery);

        if (result!=null && !result.isEmpty()){
            // 按tagSource分组，优先取用户打标（tagSource=1），当没有时才取系统打标（tagSource=0）
            Map<Integer, List<ReconDiffDetail>> groupedByDiffType = result.stream()
                    .collect(Collectors.groupingBy(ReconDiffDetail::getTagSource));
            if (groupedByDiffType.containsKey(1)){
                result = groupedByDiffType.get(1);
            }
            // 转换为VO对象
            return result.stream()
                    .map(entity -> {
                        ReconDiffDetailVO vo = new ReconDiffDetailVO();
                        vo.setId(entity.getId());
                        vo.setDiffType(entity.getDiffType());
                        return vo;
                    })
                    .collect(Collectors.toList());
        }
       return null;
    }

    @Override
    public List<ReconDiffDetailVO> selectDetailListWithPriority(Long reconViewId, String perspective) {
        // 1. 先查询用户打标记录（tag_source=1 AND is_deleted=0）
        List<ReconDiffDetailVO> userTags = this.baseMapper.selectByViewIdAndPerspective(
                reconViewId, perspective, 1);

        if (!userTags.isEmpty()) {
            // 检查是否有CLEARED
            boolean hasCleared = userTags.stream()
                    .anyMatch(vo -> "CLEARED".equals(vo.getDiffType()));

            if (hasCleared) {
                // 如果有CLEARED，只返回CLEARED（过滤掉其他记录）
                return userTags.stream()
                        .filter(vo -> "CLEARED".equals(vo.getDiffType()))
                        .collect(Collectors.toList());
            } else {
                // 没有CLEARED，返回所有用户打标记录
                return userTags;
            }
        }

        // 2. 没有用户打标记录，查询系统打标记录（tag_source=0 AND is_deleted=0）
        return this.baseMapper.selectByViewIdAndPerspective(reconViewId, perspective, 0);
    }

    @Override
    public Map<Long, String> selectBatchDiffFlagName(List<Long> reconViewIds, String perspective) {
        if (reconViewIds == null || reconViewIds.isEmpty()) {
            return new HashMap<>();
        }
        
        // 1. 批量查询所有记录（用户打标和系统打标）
        List<ReconDiffDetailVO> allDetails = this.baseMapper.selectBatchDetailList(reconViewIds, perspective);
        
        // 2. 按 reconViewId 分组
        Map<Long, List<ReconDiffDetailVO>> groupedByViewId = allDetails.stream()
                .collect(Collectors.groupingBy(ReconDiffDetailVO::getReconViewId));
        
        // 3. 对每个viewId处理优先级和CLEARED逻辑
        Map<Long, String> resultMap = new HashMap<>();
        
        for (Long viewId : reconViewIds) {
            List<ReconDiffDetailVO> details = groupedByViewId.get(viewId);
            if (details == null || details.isEmpty()) {
                resultMap.put(viewId, null);  // 没有差异标记
                continue;
            }
            
            // 分离用户打标和系统打标
            List<ReconDiffDetailVO> userTags = details.stream()
                    .filter(vo -> vo.getTagSource() != null && vo.getTagSource() == 1)
                    .collect(Collectors.toList());
            
            List<ReconDiffDetailVO> systemTags = details.stream()
                    .filter(vo -> vo.getTagSource() == null || vo.getTagSource() == 0)
                    .collect(Collectors.toList());
            
            // 优先使用用户打标
            if (!userTags.isEmpty()) {
                // 检查是否有CLEARED
                boolean hasCleared = userTags.stream()
                        .anyMatch(vo -> "CLEARED".equals(vo.getDiffType()));
                
                if (hasCleared) {
                    // 存在用户打标的CLEARED，返回null（表示已清空）
                    resultMap.put(viewId, null);
                } else {
                    // 转换为中文描述并拼接
                    String diffFlagName = userTags.stream()
                            .map(ReconDiffDetailVO::getDiffType)
                            .filter(Objects::nonNull)
                            .map(type -> {
                                DiffType diffType = DiffType.fromCode(type);
                                return diffType.getDesc();  // 使用枚举获取中文描述
                            })
                            .distinct()
                            .collect(Collectors.joining(","));
                    resultMap.put(viewId, diffFlagName.isEmpty() ? null : diffFlagName);
                }
            } else {
                // 没有用户打标，使用系统打标
                String diffFlagName = systemTags.stream()
                        .map(ReconDiffDetailVO::getDiffType)
                        .filter(Objects::nonNull)
                        .map(type -> {
                            DiffType diffType = DiffType.fromCode(type);
                            return diffType.getDesc();  // 使用枚举获取中文描述
                        })
                        .distinct()
                        .collect(Collectors.joining(","));
                resultMap.put(viewId, diffFlagName.isEmpty() ? null : diffFlagName);
            }
        }
        
        return resultMap;
    }

    @Override
    public void deleteOldSystemTagsForReconView(Long reconViewId, String perspective) {
        if (reconViewId == null || perspective == null) {
            return;
        }

        // 逻辑删除：将 is_deleted 设置为 1
        LambdaUpdateWrapper<ReconDiffDetail> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ReconDiffDetail::getReconViewId, reconViewId)
                .eq(ReconDiffDetail::getPerspective, perspective)
                .eq(ReconDiffDetail::getTagSource, 0)
                .eq(ReconDiffDetail::getIsDeleted, 0)  // 只更新未删除的记录
                .set(ReconDiffDetail::getIsDeleted, 1);
        this.update(updateWrapper);
    }
}




