package org.bsq.tms.fee.job;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xxl.job.core.log.XxlJobLogger;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.common.service.ICustomerJobTaskService;
import org.bsq.tms.common.service.IJobTaskInfoService;
import org.bsq.tms.common.task.entity.JobTaskInfo;
import org.bsq.tms.common.task.vo.JobTaskDefinition;
import org.bsq.tms.fee.common.constants.ImsApiConstants;
import org.bsq.tms.fee.modules.base.domain.entity.BaseImsWarehouse;
import org.bsq.tms.fee.modules.base.service.IBaseImsWarehouseService;
import org.bsq.tms.fee.modules.inventoryage.domain.entity.InventoryAgeDailyReport;
import org.bsq.tms.fee.modules.inventoryage.service.IInventoryAgeDailyReportService;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 同步库龄数据定时任务
 */
@Component
@Slf4j
public class SyncInventoryAgeDataJob {

    @Resource
    private IInventoryAgeDailyReportService inventoryAgeDailyReportService;

    @Resource
    private IBaseImsWarehouseService baseImsWarehouseService;

    @Resource
    private IJobTaskInfoService jobTaskInfoService;

    @Resource
    private RestTemplate commonRestTemplate;


    // 分页大小
    private static final int PAGE_SIZE = 2000;

    // API响应状态码
    private static final int SUCCESS_CODE = 0;

    // 日期格式
    private static final String DATE_FORMAT = "yyyy-MM-dd";

    @XxlJob("syncInventoryAgeDataJob")
    public ReturnT<String> syncInventoryAgeDataJob(String param) {
        XxlJobLogger.log("开始执行库龄日报数据同步任务");
        jobTaskInfoService.invoke(new JobTaskDefinition("sync_inventory_age_data_job", "IMS库龄日报数据同步任务"),
                param, new InventoryAgeDataJobTask());
        XxlJobLogger.log("库龄日报数据同步任务执行完成");
        return ReturnT.SUCCESS;
    }

    class InventoryAgeDataJobTask implements ICustomerJobTaskService {
        @Override
        public void invoke(JobTaskDefinition taskDefinition, String json, JobTaskInfo taskInfo) {
            if (StringUtils.isBlank(json)) {
                String date = DateUtil.formatDate(new Date());
                if (Objects.nonNull(taskInfo) && taskInfo.getLastSuccessDate() != null) {
                    json = DateUtil.formatDate(taskInfo.getLastSuccessDate()) + StrUtil.COMMA + date;
                } else {
                    json = date + StrUtil.COMMA + date;
                }
            }
            List<Date> dateList = parseDateParam(json);
            dateList.forEach(date -> {
                String dateStr = formatDate(date);
                syncDataForDate(dateStr);
            });
        }
    }

    /**
     * 格式化日期
     */
    private String formatDate(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT);
        return sdf.format(date);
    }

    /**
     * 同步指定日期的数据
     */
    private void syncDataForDate(String dateStr) {
        XxlJobLogger.log("开始同步 {} 的数据，日期：{}", "IMS库龄日报数据", dateStr);
        List<BaseImsWarehouse> warehouseList = baseImsWarehouseService.listActiveWarehouses();

        if (warehouseList.isEmpty()) {
            XxlJobLogger.log("未找到有效仓库（is_deleted=0），跳过同步，日期：{}", dateStr);
            return;
        }

        // 构建仓库映射
        Map<String, BaseImsWarehouse> storeCodeMap = warehouseList.stream()
                .filter(item -> item.getStoreCode() != null)
                .collect(Collectors.toMap(BaseImsWarehouse::getStoreCode, item -> item, (a, b) -> a));

        Map<String, BaseImsWarehouse> mainWarehouseMap = warehouseList.stream()
                .filter(this::isMainWarehouse)
                .filter(item -> item.getWarehouseCode() != null)
                .collect(Collectors.toMap(BaseImsWarehouse::getWarehouseCode, item -> item, (a, b) -> a));

        if (mainWarehouseMap.isEmpty()) {
            XxlJobLogger.log("未找到主仓库（is_main=1），跳过同步，日期：{}", dateStr);
            return;
        }

        List<String> storeCodes = warehouseList.stream()
                .map(BaseImsWarehouse::getStoreCode)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (storeCodes.isEmpty()) {
            XxlJobLogger.log("仓库store_code为空，跳过同步，日期：{}", dateStr);
            return;
        }

        XxlJobLogger.log("开始同步 {} 个仓库的数据（主+子），顺序执行，日期：{}", storeCodes.size(), dateStr);

        List<InventoryAgeDailyReport> finalReports = new ArrayList<>();
        for (String storeCode : storeCodes) {
            try {
                List<InventoryAgeDailyReport> reportList = fetchInventoryData(dateStr, storeCode);
                List<WarehouseFetchResult> fetchResults = List.of(new WarehouseFetchResult(storeCode, reportList));
                finalReports.addAll(transformReports(fetchResults, mainWarehouseMap, storeCodeMap));
            } catch (Exception ex) {
                XxlJobLogger.log("同步仓库数据异常，日期：{}，仓库：{}", dateStr, storeCode, ex);
            }
        }

        saveInventoryData(finalReports, dateStr, "ALL_WAREHOUSES");
    }

    /**
     * 获取库存数据
     */
    private List<InventoryAgeDailyReport> fetchInventoryData(String dateStr, String warehouseId) {
        List<InventoryAgeDailyReport> reportList = new ArrayList<>();
        int pageNum = 1;

        while (true) {
            try {
                JSONObject requestParam = buildRequestParam(dateStr, warehouseId, pageNum);
                String response = callInventoryApi(requestParam);
                JSONObject responseJson = JSON.parseObject(response);

                // 检查响应是否成功
                if (!isSuccessResponse(responseJson)) {
                    XxlJobLogger.log("调用接口失败，响应：{}，日期：{}，仓库：{}", response, dateStr, warehouseId);
                    break;
                }

                // 处理响应数据
                if (!processPageData(responseJson, reportList, dateStr)) {
                    break;
                }

                // 检查是否还有更多页面
                JSONObject data = responseJson.getJSONObject("data");
                if (!hasMorePages(data)) {
                    break;
                }

                pageNum++;

            } catch (Exception e) {
                XxlJobLogger.log("调用接口异常，日期：{}，仓库：{}", dateStr, warehouseId, e);
                break;
            }
        }

        return reportList;
    }

    /**
     * 主仓与子仓都入库，子仓的 warehouseName 替换为主仓 warehouse_code
     */
    private List<InventoryAgeDailyReport> transformReports(List<WarehouseFetchResult> fetchResults,
                                                           Map<String, BaseImsWarehouse> mainWarehouseMap,
                                                           Map<String, BaseImsWarehouse> storeCodeMap) {
        List<InventoryAgeDailyReport> result = new ArrayList<>();

        fetchResults.forEach(fetchResult -> {
            BaseImsWarehouse warehouse = storeCodeMap.get(fetchResult.storeCode());
            if (warehouse == null) {
                return;
            }
            BaseImsWarehouse mainWarehouse = findMainWarehouse(warehouse, mainWarehouseMap);
            fetchResult.reports().forEach(report -> {
                if (mainWarehouse != null && !isMainWarehouse(warehouse)) {
                    // 子仓：仅替换仓库名称为主仓编码
                    report.setWarehouseName(mainWarehouse.getWarehouseCode());
                }
                result.add(report);
            });
        });

        return result;
    }

    private boolean isMainWarehouse(BaseImsWarehouse warehouse) {
        return "1".equals(warehouse.getIsMain());
    }

    private BaseImsWarehouse findMainWarehouse(BaseImsWarehouse warehouse,
                                               Map<String, BaseImsWarehouse> mainWarehouseMap) {
        if (isMainWarehouse(warehouse)) {
            return mainWarehouseMap.get(warehouse.getWarehouseCode());
        }
        String childCode = warehouse.getWarehouseCode();
        if (childCode == null) {
            return null;
        }
        return mainWarehouseMap.entrySet().stream()
                .filter(entry -> childCode.startsWith(entry.getKey()))
                .sorted((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private record WarehouseFetchResult(String storeCode, List<InventoryAgeDailyReport> reports) {
    }

    /**
     * 处理单页数据
     *
     * @param responseJson 响应JSON
     * @param reportList   报告列表
     * @param dateStr      日期字符串
     * @return 是否成功处理数据
     */
    private boolean processPageData(JSONObject responseJson, List<InventoryAgeDailyReport> reportList, String dateStr) {
        JSONObject data = responseJson.getJSONObject("data");

        if (data == null) {
            XxlJobLogger.log("接口返回数据为空，日期：{}", dateStr);
            return false;
        }

        List<JSONObject> records = data.getJSONArray("records").toJavaList(JSONObject.class);
        List<InventoryAgeDailyReport> pageReports = convertToReportList(records, dateStr);
        reportList.addAll(pageReports);

        return true;
    }

    /**
     * 构建请求参数
     */
    private JSONObject buildRequestParam(String dateStr, String warehouseId, int pageNum) {
        JSONObject requestParam = new JSONObject();
        requestParam.put("startDate", dateStr);
        requestParam.put("endDate", dateStr);
        requestParam.put("isExport", false);
        requestParam.put("warehouseId", warehouseId);
        requestParam.put("pageNum", pageNum);
        requestParam.put("pageSize", PAGE_SIZE);
        return requestParam;
    }

    /**
     * 调用库存接口
     */
    private String callInventoryApi(JSONObject requestParam) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(requestParam.toJSONString(), headers);
        return commonRestTemplate.postForObject(ImsApiConstants.getOverseaInvDailySummaryUrl(), entity, String.class);
    }

    /**
     * 判断响应是否成功
     */
    private boolean isSuccessResponse(JSONObject responseJson) {
        return responseJson.getInteger("code") == SUCCESS_CODE && responseJson.getBoolean("success");
    }

    /**
     * 判断是否还有更多页面
     */
    private boolean hasMorePages(JSONObject data) {
        int current = data.getInteger("current");
        int pages = data.getInteger("pages");
        return current < pages;
    }

    /**
     * 转换JSON记录为报告对象列表
     */
    private List<InventoryAgeDailyReport> convertToReportList(List<JSONObject> records, String dateStr) {
        List<InventoryAgeDailyReport> reportList = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT);

        records.forEach(record -> {
            try {
                InventoryAgeDailyReport report = createReportFromRecord(record, sdf);
                reportList.add(report);
            } catch (Exception e) {
                log.error("转换记录失败，日期：{}，记录：{}", dateStr, record.toJSONString(), e);
            }
        });

        return reportList;
    }

    /**
     * 从JSON记录创建报告对象
     */
    private InventoryAgeDailyReport createReportFromRecord(JSONObject record, SimpleDateFormat sdf) throws ParseException {
        InventoryAgeDailyReport report = new InventoryAgeDailyReport();
        report.setSnapshotDate(sdf.parse(record.getString("snapshotDate")));
        report.setWarehouseId(record.getString("warehouseId"));
        report.setWarehouseName(record.getString("warehouseName"));
        report.setSku(record.getString("sku"));
        report.setInboundDate(sdf.parse(record.getString("inboundDate")));
        report.setChannel(record.getString("channel"));
        report.setChannelName(record.getString("channelName"));
        report.setQty(record.getInteger("qty"));
        report.setVolume(new BigDecimal(record.getString("volume")));
        report.setAge(record.getInteger("age"));
        return report;
    }

    /**
     * 保存库存数据
     */
    private void saveInventoryData(List<InventoryAgeDailyReport> reportList, String dateStr, String warehouseId) {
        if (reportList.isEmpty()) {
            XxlJobLogger.log("没有需要保存的库龄数据，日期：{}，仓库：{}", dateStr, warehouseId);
            return;
        }

        XxlJobLogger.log("准备保存 {} 条库龄数据，日期：{}，仓库：{}", reportList.size(), dateStr, warehouseId);
        try {
            boolean success = inventoryAgeDailyReportService.saveOrUpdateBatchByUniqueKey(reportList);
            if (success) {
                XxlJobLogger.log("成功保存 {} 条库龄数据，日期：{}，仓库：{}", reportList.size(), dateStr, warehouseId);
            } else {
                XxlJobLogger.log("保存库龄数据返回失败状态，共 {} 条数据，日期：{}，仓库：{}", reportList.size(), dateStr, warehouseId);
            }
        } catch (Exception e) {
            XxlJobLogger.log("保存库龄数据异常，共 {} 条数据，日期：{}，仓库：{}", reportList.size(), dateStr, warehouseId, e);
        }
    }

    /**
     * 解析日期参数
     *
     * @param param 参数字符串，格式如 '2024-06-01,2024-06-10'
     * @return 日期列表
     */
    private List<Date> parseDateParam(String param) {
        List<Date> dateList = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

        try {
            String[] dates = param.split(StrUtil.COMMA);
            if (dates.length == 1) {
                // 单个日期
                dateList.add(sdf.parse(dates[0]));
            } else if (dates.length == 2) {
                // 日期范围
                Date startDate = sdf.parse(dates[0]);
                Date endDate = sdf.parse(dates[1]);

                Calendar calendar = Calendar.getInstance();
                calendar.setTime(startDate);

                while (calendar.getTime().before(endDate) || calendar.getTime().equals(endDate)) {
                    dateList.add(calendar.getTime());
                    calendar.add(Calendar.DAY_OF_MONTH, 1);
                }
            }
        } catch (ParseException e) {
            XxlJobLogger.log("解析日期参数失败：{}", param, e);
            // 如果解析失败，默认同步当天
            dateList.add(new Date());
        }

        return dateList;
    }
}