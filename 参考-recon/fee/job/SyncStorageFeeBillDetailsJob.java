package org.bsq.tms.fee.job;

import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import lombok.extern.slf4j.Slf4j;
import org.bsq.tms.fee.common.enums.BillType;
import org.bsq.tms.fee.common.enums.WarehouseType;
import org.bsq.tms.fee.integration.third.service.ThirdPartyApiService;
import org.bsq.tms.fee.modules.storage.service.StorageBillRentWideService;
import org.bsq.tms.fee.modules.storage.service.StorageBillWideService;
import org.jeecg.bestqi.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import static com.xxl.job.core.biz.model.ReturnT.FAIL;
import static com.xxl.job.core.biz.model.ReturnT.SUCCESS;

/**
 * @description:
 * @author: stan
 * @create: 2025-11-25 14:09
 */
@Slf4j
@Component
public class SyncStorageFeeBillDetailsJob {

    @Autowired
    private ThirdPartyApiService thirdPartyApiService;

    @Autowired
    private StorageBillRentWideService storageBillRentWideService;

    /**
     * 恒健仓租费同步任务
     * 1. 同步恒健仓储费账单明细到 storage_bill_detail_hj 表
     * 2. 将 storage_bill_detail_hj 表的数据同步到 storage_bill_rent_wide 表
     *
     * @param param 任务参数（可选）
     * @return 任务执行结果
     */
    @XxlJob("syncStorageFeeBillDetailsJob")
    public ReturnT<String> execute(String param) {
        // job设置当前用户system，务必设置，否则后续处理拿不到用户，finally务必执行UserContext.clear();
        UserContext.setCurrentUserId(UserContext.SYSTEM);
        XxlJobLogger.log("开始同步恒健仓储费账单明细");
        log.info("开始同步恒健仓储费账单明细，参数：{}", param);

        long startTime = System.currentTimeMillis();

        try {
            // 第一步：执行同步恒健仓储费账单明细到 storage_bill_detail_hj 表
            String syncResult = thirdPartyApiService.syncBillDetails(WarehouseType.HENGJIAN, BillType.STORAGE_FEE, param);
            XxlJobLogger.log("恒健仓储费账单明细同步完成：{}", syncResult);
            log.info("恒健仓储费账单明细同步完成：{}", syncResult);

            // 第二步：将 storage_bill_detail_hj 表的数据同步到 storage_bill_rent_wide 表
            XxlJobLogger.log("开始同步数据到仓储租金宽表");
            log.info("开始同步数据到仓储租金宽表");
            int syncCount = storageBillRentWideService.syncFromStorageBillDetailHj();
            XxlJobLogger.log("仓储租金宽表同步完成，共同步 {} 条数据", syncCount);
            log.info("仓储租金宽表同步完成，共同步 {} 条数据", syncCount);

            long endTime = System.currentTimeMillis();
            long costTime = endTime - startTime;

            String successMsg = String.format("同步恒健仓储费账单明细同步任务执行成功，耗时：%d ms，%s，仓储租金宽表同步：%d 条", 
                    costTime, syncResult, syncCount);
            XxlJobLogger.log(successMsg);
            log.info(successMsg);
            return SUCCESS;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            long costTime = endTime - startTime;

            String errorMsg = String.format("同步恒健仓储费账单明细同步任务执行失败，耗时：%d ms，错误信息：%s",
                    costTime, e.getMessage());
            XxlJobLogger.log(errorMsg);
            log.error(errorMsg, e);
            return FAIL;
        } finally {
            UserContext.clear();
        }
    }
}
