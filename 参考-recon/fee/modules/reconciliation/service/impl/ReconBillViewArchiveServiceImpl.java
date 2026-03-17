package org.bsq.tms.fee.modules.reconciliation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.constants.ReconConstants;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillView;
import org.bsq.tms.fee.modules.reconciliation.domain.entity.ReconBillViewArchive;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewArchiveMapper;
import org.bsq.tms.fee.modules.reconciliation.mapper.ReconBillViewMapper;
import org.bsq.tms.fee.modules.reconciliation.service.ReconBillViewArchiveService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
* @author linyinghao
* @description 针对表【recon_bill_view_archive(对账结果视图-账单视角)】的数据库操作Service实现
* @createDate 2025-12-11 20:12:17
*/
@Slf4j
@Service
public class ReconBillViewArchiveServiceImpl extends ServiceImpl<ReconBillViewArchiveMapper, ReconBillViewArchive>
    implements ReconBillViewArchiveService{

    private final ReconBillViewMapper reconBillViewMapper;


    public ReconBillViewArchiveServiceImpl(ReconBillViewMapper reconBillViewMapper) {
        this.reconBillViewMapper = reconBillViewMapper;
    }


    /**
     * 归档单个批次（独立事务）
     *
     * @param pendingRecords 待归档记录
     * @return 归档的记录数
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int archiveBatch(List<ReconBillView> pendingRecords) {
        String archiveBatchId = UUID.randomUUID().toString().replace("-", "");
        Date archiveTime = new Date();

        // 批量复制到归档表
        List<ReconBillViewArchive> archiveRecords = pendingRecords.stream()
                .map(r -> convertToArchive(r, archiveBatchId, archiveTime))
                .toList();
        
        this.saveBatch(archiveRecords, ReconConstants.BATCH_SIZE);
        
        // 删除原表记录
        List<Long> ids = pendingRecords.stream()
                .map(ReconBillView::getId)
                .toList();
        LambdaQueryWrapper<ReconBillView> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.in(ReconBillView::getId, ids);
        reconBillViewMapper.delete(deleteWrapper);
        
        return pendingRecords.size();
    }

    /**
     * 转换为归档对象
     *
     * @param source 源对象
     * @param archiveBatchId 归档批次ID
     * @param archiveTime 归档时间
     * @return 归档对象
     */
    private ReconBillViewArchive convertToArchive(ReconBillView source,
                                                  String archiveBatchId, Date archiveTime) {
        ReconBillViewArchive archive = new ReconBillViewArchive();
        BeanUtils.copyProperties(source, archive, "id");
        archive.setId(null); // 归档表使用新的主键
        archive.setArchiveStatus(ArchiveStatusEnum.ARCHIVED.getCode());
        archive.setArchivedTime(archiveTime);
        archive.setArchivedBatchId(archiveBatchId);
        return archive;
    }
}




