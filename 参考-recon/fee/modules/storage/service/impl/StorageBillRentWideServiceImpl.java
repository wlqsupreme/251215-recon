package org.bsq.tms.fee.modules.storage.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.ArchiveStatusEnum;
import org.bsq.tms.fee.integration.third.entity.StorageBillDetailHj;
import org.bsq.tms.fee.integration.third.repository.StorageBillDetailMapper;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;
import org.bsq.tms.fee.modules.base.service.IBaseImsWarehouseService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;
import org.bsq.tms.fee.modules.storage.mapper.StorageBillRentWideMapper;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author linyinghao
 * @description 针对表【storage_bill_rent_wide(仓储租金宽表)】的数据库操作Service实现
 * @createDate 2025-10-10 17:41:44
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageBillRentWideServiceImpl extends ServiceImpl<StorageBillRentWideMapper, StorageBillRentWide>
        implements StorageBillRentWideService {

    private final StorageBillRentWideMapper storageBillRentWideMapper;

    private final StorageBillDetailMapper storageBillDetailMapper;

    private final IBaseImsWarehouseService iBaseImsWarehouseService;
    /**
     * 日期格式化器：yyyy-MM-dd
     */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 系统用户标识
     */
    private static final String SYSTEM_USER = "system";

    /**
     * 恒健服务商名称
     */
    private static final String VENDOR_NAME = "恒健";

    /**
     * 恒健服务商编码
     */
    private static final String VENDOR_CODE = "COPEHK";

    /**
     * Sheet名称
     */
    private static final String SHEET_NAME = "仓租明细";

    /**
     * 数据来源：API
     */
    private static final String DATA_SOURCE = "api";

    /**
     * 归档状态：正常
     */
    private static final Integer ARCHIVE_STATUS_NORMAL = 0;

    /**
     * 每页处理的记录数
     */
    private static final int PAGE_SIZE = 1000;

    /**
     * 批量保存的批次大小
     */
    private static final int BATCH_SIZE = 500;


    @Override
    @Transactional(rollbackFor = Exception.class)
    public int syncFromStorageBillDetailHj() {
        log.info("开始同步恒健仓储费账单明细到仓储租金宽表（只同步当天更新的数据）");
        long startTime = System.currentTimeMillis();

        try {
            // 计算当天的开始时间（00:00:00）和结束时间（第二天 00:00:00）
            LocalDate today = LocalDate.now();
            LocalDateTime startDate = today.atStartOfDay();
            LocalDateTime endDate = today.plusDays(1).atStartOfDay();

            log.info("查询当天（{}）更新的恒健仓储费账单明细数据", today.format(DATE_FORMATTER));

            // 查询当天更新的总记录数
            long totalCount = storageBillDetailMapper.selectCountByUpdatedAt(startDate, endDate);
            if (totalCount == 0) {
                log.info("未查询到当天更新的恒健仓储费账单明细数据，同步结束");
                return 0;
            }

            log.info("查询到 {} 条当天更新的恒健仓储费账单明细数据，开始分页处理，每页 {} 条", totalCount, PAGE_SIZE);

            // 计算总页数
            int totalPages = (int) Math.ceil((double) totalCount / PAGE_SIZE);
            int processedCount = 0;
            int currentPage = 1;

            List<BaseImsWarehouse> baseImsWarehouses = iBaseImsWarehouseService.listActiveWarehouses();
            Map<String, String> warehouseCodeMap = baseImsWarehouses.stream().filter(e->e.getIsMain().equals(1)).collect(Collectors.toMap(BaseImsWarehouse::getOverseasWarehouseCode,
                    BaseImsWarehouse::getWarehouseCode, (a, b) -> a));

            // 分页循环处理
            while (currentPage <= totalPages) {
                int offset = (currentPage - 1) * PAGE_SIZE;
                log.info("开始处理第 {}/{} 页数据，偏移量：{}，每页：{} 条", currentPage, totalPages, offset, PAGE_SIZE);

                // 分页查询当天更新的数据
                List<StorageBillDetailHj> sourceList = storageBillDetailMapper.selectByUpdatedAtPage(startDate, endDate, offset, PAGE_SIZE);
                if (CollUtil.isEmpty(sourceList)) {
                    log.warn("第 {} 页未查询到数据，跳过", currentPage);
                    currentPage++;
                    continue;
                }

                log.info("第 {} 页查询到 {} 条数据，开始转换", currentPage, sourceList.size());

                // 转换为仓储租金宽表实体
                List<StorageBillRentWide> targetList = convertToStorageBillRentWide(sourceList,warehouseCodeMap);
                if (CollUtil.isEmpty(targetList)) {
                    log.warn("第 {} 页转换后的数据为空，跳过", currentPage);
                    currentPage++;
                    continue;
                }

                log.info("第 {} 页转换完成，共 {} 条数据，开始批量保存或更新", currentPage, targetList.size());

                // 分批保存或更新（避免单次保存数据量过大）
                int batchCount = (int) Math.ceil((double) targetList.size() / BATCH_SIZE);
                for (int i = 0; i < batchCount; i++) {
                    int fromIndex = i * BATCH_SIZE;
                    int toIndex = Math.min(fromIndex + BATCH_SIZE, targetList.size());
                    List<StorageBillRentWide> batchList = targetList.subList(fromIndex, toIndex);

                    // 保存或更新数据
                    saveOrUpdateBatch(batchList);

                    log.debug("第 {} 页第 {}/{} 批次保存或更新成功，共 {} 条数据", currentPage, i + 1, batchCount, batchList.size());
                }

                processedCount += targetList.size();
                log.info("第 {}/{} 页处理完成，已处理 {} 条数据", currentPage, totalPages, processedCount);

                currentPage++;
            }

            long endTime = System.currentTimeMillis();
            long costTime = endTime - startTime;
            log.info("同步恒健仓储费账单明细到仓储租金宽表完成，共处理 {} 条数据，耗时：{} ms，平均速度：{} 条/秒",
                    processedCount, costTime, costTime > 0 ? (processedCount * 1000 / costTime) : 0);

            return processedCount;
        } catch (Exception e) {
            log.error("同步恒健仓储费账单明细到仓储租金宽表失败", e);
            throw new RuntimeException("同步恒健仓储费账单明细到仓储租金宽表失败：" + e.getMessage(), e);
        }
    }

    /**
     * 将恒健仓储费账单明细转换为仓储租金宽表实体
     *
     * @param sourceList 恒健仓储费账单明细列表
     * @return 仓储租金宽表实体列表
     */
    private List<StorageBillRentWide> convertToStorageBillRentWide(List<StorageBillDetailHj> sourceList,Map<String, String> warehouseCodeMap) {
        List<StorageBillRentWide> targetList = new ArrayList<>();
        Date now = new Date();

        for (StorageBillDetailHj source : sourceList) {
            StorageBillRentWide target = new StorageBillRentWide();

            // 固定值字段
            target.setVendorName(VENDOR_NAME);
            target.setVendorCode(VENDOR_CODE);
            target.setSheetName(SHEET_NAME);
            target.setDataSource(DATA_SOURCE);
            target.setArchiveStatus(ARCHIVE_STATUS_NORMAL);
            target.setCreatedBy(SYSTEM_USER);
            target.setUpdatedBy(SYSTEM_USER);
            target.setCreatedTime(now);
            target.setUpdatedTime(now);

            // 映射字段
            // billing_date: storage_bill_detail_hj.snapshot_at 的值（转换为Date）
            if (source.getSnapshotAt() != null) {
                target.setBillingDate(Date.from(source.getSnapshotAt().atStartOfDay(ZoneId.systemDefault()).toInstant()));
            }

            // warehouse_name: 根据 org_warehouse_code 映射
            target.setWarehouseName(warehouseCodeMap.get(source.getOrgWarehouseCode()));

            // inbound_order_no: storage_bill_detail_hj.source_no
            target.setInboundOrderNo(source.getSourceNo());

            // inventory_type: storage_bill_detail_hj.inventory_type
            target.setInventoryType(source.getInventoryType());

            // overseas_sku: storage_bill_detail_hj.sku
            target.setOverseasSku(source.getSku());

            // quantity: storage_bill_detail_hj.inventory_qty
            target.setQuantity(source.getInventoryQty());

            // single_volume_m3: storage_bill_detail_hj.count（转换为BigDecimal）
            if (source.getCount() != null) {
                target.setSingleVolumeM3(BigDecimal.valueOf(source.getCount()));
            }

            // storage_age_days: storage_bill_detail_hj.storage_days（转换为Long）
            if (source.getStorageDays() != null) {
                target.setStorageAgeDays(source.getStorageDays().longValue());
            }

            // length_cm: storage_bill_detail_hj.length（转换为BigDecimal）
            if (source.getLength() != null) {
                target.setLengthCm(BigDecimal.valueOf(source.getLength()));
            }

            // width_cm: storage_bill_detail_hj.width（转换为BigDecimal）
            if (source.getWidth() != null) {
                target.setWidthCm(BigDecimal.valueOf(source.getWidth()));
            }

            // height_cm: storage_bill_detail_hj.height（转换为BigDecimal）
            if (source.getHeight() != null) {
                target.setHeightCm(BigDecimal.valueOf(source.getHeight()));
            }

            // storage_rent_fee: storage_bill_detail_hj.cost（转换为BigDecimal）
            if (source.getCost() != null) {
                target.setStorageRentFee(BigDecimal.valueOf(source.getCost()));
            }

            // currency: storage_bill_detail_hj.currency
            target.setCurrency(source.getCurrency());

            // invoice_no: storage_bill_detail_hj.id（转换为字符串）
            if (source.getId() != null) {
                target.setInvoiceNo(String.valueOf(source.getId()));
            }

            // country_code: 国家代码（暂时设为null，如有数据来源请补充）
            target.setCountryCode(null);

            targetList.add(target);
        }

        return targetList;
    }

    /**
     * 批量保存或更新仓储租金宽表数据
     * 根据 invoice_no 和 data_source='api' 判断是否存在，存在则更新，不存在则新增
     *
     * @param targetList 仓储租金宽表实体列表
     */
    private void saveOrUpdateBatch(List<StorageBillRentWide> targetList) {
        if (CollUtil.isEmpty(targetList)) {
            return;
        }

        Date now = new Date();
        List<StorageBillRentWide> insertList = new ArrayList<>();
        List<StorageBillRentWide> updateList = new ArrayList<>();

        // 收集所有需要查询的 invoice_no
        List<String> invoiceNos = targetList.stream()
                .map(StorageBillRentWide::getInvoiceNo)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(invoiceNos)) {
            log.warn("批量保存的数据中没有有效的 invoice_no，跳过保存");
            return;
        }

        // 批量查询已存在的记录
        LambdaQueryWrapper<StorageBillRentWide> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(StorageBillRentWide::getInvoiceNo, invoiceNos)
                .eq(StorageBillRentWide::getDataSource, DATA_SOURCE);
        List<StorageBillRentWide> existingList = this.list(queryWrapper);

        // 构建 invoiceNo -> existing 的映射
        Map<String, StorageBillRentWide> existingMap = existingList.stream()
                .collect(Collectors.toMap(StorageBillRentWide::getInvoiceNo, item -> item, (v1, v2) -> v1));

        // 分类处理：需要新增的和需要更新的
        for (StorageBillRentWide target : targetList) {
            if (StrUtil.isBlank(target.getInvoiceNo())) {
                log.warn("数据缺少 invoice_no，跳过：{}", target);
                continue;
            }

            StorageBillRentWide existing = existingMap.get(target.getInvoiceNo());

            if (existing != null) {
                // 存在则更新
                target.setId(existing.getId());
                target.setCreatedBy(existing.getCreatedBy());
                target.setCreatedTime(existing.getCreatedTime());
                target.setUpdatedBy(SYSTEM_USER);
                target.setUpdatedTime(now);
                updateList.add(target);
            } else {
                // 不存在则新增
                target.setId(null);
                target.setCreatedBy(SYSTEM_USER);
                target.setCreatedTime(now);
                target.setUpdatedBy(SYSTEM_USER);
                target.setUpdatedTime(now);
                insertList.add(target);
            }
        }

        // 批量新增
        if (CollUtil.isNotEmpty(insertList)) {
            boolean insertResult = this.saveBatch(insertList);
            if (!insertResult) {
                log.error("批量新增仓储租金宽表数据失败，共 {} 条", insertList.size());
                throw new RuntimeException("批量新增仓储租金宽表数据失败");
            }
            log.debug("批量新增仓储租金宽表数据成功，共 {} 条", insertList.size());
        }

        // 批量更新
        if (CollUtil.isNotEmpty(updateList)) {
            boolean updateResult = this.updateBatchById(updateList);
            if (!updateResult) {
                log.error("批量更新仓储租金宽表数据失败，共 {} 条", updateList.size());
                throw new RuntimeException("批量更新仓储租金宽表数据失败");
            }
            log.debug("批量更新仓储租金宽表数据成功，共 {} 条", updateList.size());
        }
    }


    @Override
    public void markOldRecordsAsPendingArchive(List<Long> recordIds) {
        if (CollUtil.isEmpty(recordIds)) {
            return;
        }
        try {
            LambdaUpdateWrapper<StorageBillRentWide> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(StorageBillRentWide::getRecordId, recordIds)
                    .set(StorageBillRentWide::getArchiveStatus, ArchiveStatusEnum.PENDING_ARCHIVE.getCode());
            this.update(updateWrapper);
            log.info("已标记旧记录为待归档 | recordIdCount={}", recordIds.size());
        } catch (Exception e) {
            log.warn("标记旧记录为待归档失败 | error={}", e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> queryRentAccrualData(LocalDate startDate, LocalDate endDate, String warehouseCode) {
        log.info("查询仓租计提数据: startDate={}, endDate={}, warehouseCode={}", 
                startDate, endDate, warehouseCode);
        
        List<Map<String, Object>> result = storageBillRentWideMapper.queryRentAccrualData(
                startDate, endDate, warehouseCode);
        
        log.info("查询仓租计提数据完成: recordCount={}", result.size());
        return result;
    }
}




