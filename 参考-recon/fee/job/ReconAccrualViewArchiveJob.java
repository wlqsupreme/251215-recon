package org.bsq.tms.fee.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.constants.ReconConstants;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconAccrualView;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconAccrualViewMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconAccrualViewArchiveService;
import org.jeecg.bestqi.UserContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 计提视角对账结果归档定时任务
 * <p>
 * 对 recon_accrual_view 表中待归档的记录进行归档
 * 归档条件：archive_status=1（待归档）
 * 归档流程：将数据复制到归档表，然后删除原表记录
 * 
 * @author TMS Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReconAccrualViewArchiveJob {

    private final ReconAccrualViewArchiveService reconAccrualViewArchiveService;
    private final ReconAccrualViewMapper reconAccrualViewMapper;

    /**
     * 计提视角对账结果归档任务
     * <p>
     * 归档待归档的记录
     * 
     * @param param 任务参数（可选，暂不使用）
     * @return 执行结果
     */
    @XxlJob("reconAccrualViewArchiveJob")
    public ReturnT<String> execute(String param) {
        XxlJobLogger.log("开始执行计提视角对账结果归档任务");
        UserContext.setCurrentUserId(UserContext.SYSTEM);

        try {
            int archivedCount = archivePendingRecords();
            XxlJobLogger.log("计提视角对账结果归档任务完成 | 已归档: {} 条", archivedCount);
            return ReturnT.SUCCESS;
        } catch (Exception e) {
            log.error("计提视角对账结果归档任务执行失败", e);
            XxlJobLogger.log("计提视角对账结果归档任务执行失败: {}", e.getMessage());
            return ReturnT.FAIL;
        } finally {
            UserContext.clear();
        }
    }


    /**
     * 归档计提视角对账结果
     * <p>
     * 小批次归档，每个批次独立事务
     *
     * @return 归档的记录数
     */
    public int archivePendingRecords() {
        int totalArchived = 0;
        int loopCount = 0;

        while (loopCount < ReconConstants.MAX_LOOP_COUNT) {
            loopCount++;

            // 查询待归档的计提视角记录
            LambdaQueryWrapper<ReconAccrualView> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ReconAccrualView::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode())
                    .last("LIMIT " + ReconConstants.BATCH_SIZE);
            List<ReconAccrualView> pendingRecords = reconAccrualViewMapper.selectList(queryWrapper);

            if (pendingRecords == null || pendingRecords.isEmpty()) {
                break;
            }

            try {
                // 通过代理对象调用，确保事务生效
                int archived = reconAccrualViewArchiveService.archiveBatch(pendingRecords);
                totalArchived += archived;
                log.info("计提视角归档进度: 已归档 {} 条", totalArchived);
            } catch (Exception e) {
                log.warn("计提视角归档批次失败，跳过当前批次 | error={}", e.getMessage(), e);
            }
        }

        if (loopCount >= ReconConstants.MAX_LOOP_COUNT) {
            log.warn("计提视角归档达到最大循环次数限制 | 已归档: {}", totalArchived);
        }

        return totalArchived;
    }
}

