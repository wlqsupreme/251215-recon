package org.bsq.tms.fee.modules.storage.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.fee.modules.storage.domain.entity.StorageBillRentWide;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * @author linyinghao
 * @description 针对表【storage_bill_rent_wide(仓储租金宽表)】的数据库操作Service
 * @createDate 2025-10-10 17:41:44
 */
public interface StorageBillRentWideService extends IService<StorageBillRentWide> {



    /**
     * 同步恒健仓储费账单明细到仓储租金宽表
     * 将 storage_bill_detail_hj 表的数据按照映射关系同步到 storage_bill_rent_wide 表
     *
     * @return 同步的记录数
     */
    int syncFromStorageBillDetailHj();

    /**
     * 标记相同recordId的旧记录为待归档
     * 
     * @param recordIds 记录ID集合
     */
    void markOldRecordsAsPendingArchive(List<Long> recordIds);

    /**
     * 查询仓租计提数据（场景1&2：自营仓和配件）
     * 
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param warehouseCode 仓库代码（可选）
     * @return 仓租计提原始数据
     */
    List<Map<String, Object>> queryRentAccrualData(LocalDate startDate, LocalDate endDate, String warehouseCode);
}
