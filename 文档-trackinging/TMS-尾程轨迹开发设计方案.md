# 260126

### 1. 核心工具类

  

#### 1.1 工作日计算器 - `WorkingDayCalculator.java`

  

核心类，负责计算工作日：

  

```134:155:tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/track/util/WorkingDayCalculator.java

public static boolean isWorkingDay(LocalDate date, Set<LocalDate> holidays,

Boolean saturdayWorking, Boolean sundayWorking) {

// 检查是否为节假日

if (holidays != null && holidays.contains(date)) {

return false;

}

  

DayOfWeek dayOfWeek = date.getDayOfWeek();

  

// 检查周六

if (dayOfWeek == DayOfWeek.SATURDAY) {

return Boolean.TRUE.equals(saturdayWorking);

}

  

// 检查周日

if (dayOfWeek == DayOfWeek.SUNDAY) {

return Boolean.TRUE.equals(sundayWorking);

}

  

// 周一到周五默认为工作日

return true;

}

```

  

计算两个时间点之间的工作日数量：

  

```86:123:tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/track/util/WorkingDayCalculator.java

public static long calculateWorkingDays(LocalDateTime startTime, LocalDateTime endTime,

WorkingDayContextDTO context) {

if (startTime == null || endTime == null) {

return 0;

}

  

// 处理截单时间：如果起始时间超过截单时间，算到下一个工作日

LocalDate startDate = startTime.toLocalDate();

if (context != null && context.getCutoffTime() != null) {

LocalTime cutoffTime = context.getCutoffTime();

if (startTime.toLocalTime().isAfter(cutoffTime)) {

// 超过截单时间，从下一天开始计算

startDate = startDate.plusDays(1);

}

}

  

LocalDate endDate = endTime.toLocalDate();

  

if (startDate.isAfter(endDate)) {

return 0;

}

  

long workingDays = 0;

LocalDate current = startDate;

  

Set<LocalDate> holidays = context != null ? context.getHolidays() : null;

Boolean saturdayWorking = context != null ? context.getSaturdayWorking() : false;

Boolean sundayWorking = context != null ? context.getSundayWorking() : false;

  

while (!current.isAfter(endDate)) {

if (isWorkingDay(current, holidays, saturdayWorking, sundayWorking)) {

workingDays++;

}

current = current.plusDays(1);

}

  

return workingDays;

}

```

  

#### 1.2 时长计算工具 - `DurationHoursUtils.java`

  

计算时长（小时），排除节假日和周末：

  

```25:104:tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/common/util/DurationHoursUtils.java

public static BigDecimal calculateDurationHoursExcludingHolidays(

LocalDateTime startTime,

LocalDateTime endTime,

List<BaseCountryHolidays> countryHolidays) {

if (startTime == null || endTime == null) {

return null;

}

  

// 计算总时长（小时）

BigDecimal totalDuration = calculateDurationHours(startTime, endTime);

if (totalDuration == null) {

return null;

}

  

// 提取节假日日期集合

Set<LocalDate> holidayDates = null;

if (countryHolidays != null && !countryHolidays.isEmpty()) {

holidayDates = countryHolidays.stream()

.map(BaseCountryHolidays::getHolidays)

.filter(date -> date != null)

.collect(Collectors.toSet());

}

  

LocalDate startDate = startTime.toLocalDate();

LocalDate endDate = endTime.toLocalDate();

  

// 判断日期是否是周末

boolean isStartDateWeekend = isWeekend(startDate);

boolean isEndDateWeekend = isWeekend(endDate);

  

// 如果开始时间和结束时间在同一天

if (startDate.equals(endDate)) {

// 如果该天是节假日或周末，排除整个时长

boolean isHoliday = holidayDates != null && holidayDates.contains(startDate);

if (isHoliday || isStartDateWeekend) {

return BigDecimal.ZERO;

}

// 如果不是节假日也不是周末，直接返回总时长（保留1位小数）

return totalDuration.setScale(1, RoundingMode.HALF_UP);

}

  

// 开始时间和结束时间不在同一天的情况

BigDecimal excludedHours = BigDecimal.ZERO;

  

// 1. 处理开始日期：如果是节假日或周末，排除从开始时间到当天24点的时长

boolean isStartDateHoliday = holidayDates != null && holidayDates.contains(startDate);

if (isStartDateHoliday || isStartDateWeekend) {

LocalDateTime endOfStartDay = startDate.plusDays(1).atStartOfDay();

BigDecimal startDayExcludedHours = calculateDurationHours(startTime, endOfStartDay);

if (startDayExcludedHours != null) {

excludedHours = excludedHours.add(startDayExcludedHours);

}

}

  

// 2. 处理结束日期：如果是节假日或周末，排除从当天0点到结束时间的时长

boolean isEndDateHoliday = holidayDates != null && holidayDates.contains(endDate);

if (isEndDateHoliday || isEndDateWeekend) {

LocalDateTime startOfEndDay = endDate.atStartOfDay();

BigDecimal endDayExcludedHours = calculateDurationHours(startOfEndDay, endTime);

if (endDayExcludedHours != null) {

excludedHours = excludedHours.add(endDayExcludedHours);

}

}

  

// 3. 处理中间的完整日期：如果是节假日或周末，排除完整的24小时

LocalDate currentDate = startDate.plusDays(1);

while (currentDate.isBefore(endDate)) {

boolean isCurrentDateHoliday = holidayDates != null && holidayDates.contains(currentDate);

boolean isCurrentDateWeekend = isWeekend(currentDate);

if (isCurrentDateHoliday || isCurrentDateWeekend) {

excludedHours = excludedHours.add(BigDecimal.valueOf(24));

}

currentDate = currentDate.plusDays(1);

}

  

BigDecimal result = totalDuration.subtract(excludedHours);

result = result.compareTo(BigDecimal.ZERO) > 0 ? result : BigDecimal.ZERO;

// 保留1位小数

return result.setScale(1, RoundingMode.HALF_UP);

}

```

  

判断是否为周末：

  

```112:118:tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/common/util/DurationHoursUtils.java

public static boolean isWeekend(LocalDate date) {

if (date == null) {

return false;

}

DayOfWeek dayOfWeek = date.getDayOfWeek();

return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;

}

```

  

### 2. 使用场景

  

#### 2.1 订单归属日期刷新任务 - `OrderAssignDateRefreshJob.java`

  

判断是否为工作日（考虑加班日）：

  

```318:337:tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/job/warnRule/OrderAssignDateRefreshJob.java

private boolean isWorkingDay(LocalDate date, WorkingDayContextDTO context) {

DayOfWeek dayOfWeek = date.getDayOfWeek();

  

// 周一到周五是工作日

if (dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY) {

return true;

}

  

// 检查周六是否为加班日

if (dayOfWeek == DayOfWeek.SATURDAY) {

return Boolean.TRUE.equals(context.getSaturdayWorking());

}

  

// 检查周日是否为加班日

if (dayOfWeek == DayOfWeek.SUNDAY) {

return Boolean.TRUE.equals(context.getSundayWorking());

}

  

return false;

}

```

  

#### 2.2 物流轨迹更新处理器 - `TrackingLogisticsTrackDetailHandler.java`

  

计算签收时长时排除节假日和周末：

  

```424:503:tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/integration/mq/handler/TrackingLogisticsTrackDetailHandler.java

private BigDecimal calculateDurationHoursExcludingHolidays(

LocalDateTime startTime,

LocalDateTime endTime,

List<BaseCountryHolidays> countryHolidays) {

if (startTime == null || endTime == null) {

return null;

}

  

// 计算总时长（小时）

BigDecimal totalDuration = calculateDurationHours(startTime, endTime);

if (totalDuration == null) {

return null;

}

  

// 提取节假日日期集合

Set<LocalDate> holidayDates = null;

if (countryHolidays != null && !countryHolidays.isEmpty()) {

holidayDates = countryHolidays.stream()

.map(BaseCountryHolidays::getHolidays)

.filter(Objects::nonNull)

.collect(Collectors.toSet());

}

  

LocalDate startDate = startTime.toLocalDate();

LocalDate endDate = endTime.toLocalDate();

  

// 判断日期是否是周末

boolean isStartDateWeekend = isWeekend(startDate);

boolean isEndDateWeekend = isWeekend(endDate);

  

// 如果开始时间和结束时间在同一天

if (startDate.equals(endDate)) {

// 如果该天是节假日或周末，排除整个时长

boolean isHoliday = holidayDates != null && holidayDates.contains(startDate);

if (isHoliday || isStartDateWeekend) {

return BigDecimal.ZERO;

}

// 如果不是节假日也不是周末，直接返回总时长（保留1位小数）

return totalDuration.setScale(1, RoundingMode.HALF_UP);

}

  

// 开始时间和结束时间不在同一天的情况

BigDecimal excludedHours = BigDecimal.ZERO;

  

// 1. 处理开始日期：如果是节假日或周末，排除从开始时间到当天24点的时长

boolean isStartDateHoliday = holidayDates != null && holidayDates.contains(startDate);

if (isStartDateHoliday || isStartDateWeekend) {

LocalDateTime endOfStartDay = startDate.plusDays(1).atStartOfDay();

BigDecimal startDayExcludedHours = calculateDurationHours(startTime, endOfStartDay);

if (startDayExcludedHours != null) {

excludedHours = excludedHours.add(startDayExcludedHours);

}

}

  

// 2. 处理结束日期：如果是节假日或周末，排除从当天0点到结束时间的时长

boolean isEndDateHoliday = holidayDates != null && holidayDates.contains(endDate);

if (isEndDateHoliday || isEndDateWeekend) {

LocalDateTime startOfEndDay = endDate.atStartOfDay();

BigDecimal endDayExcludedHours = calculateDurationHours(startOfEndDay, endTime);

if (endDayExcludedHours != null) {

excludedHours = excludedHours.add(endDayExcludedHours);

}

}

  

// 3. 处理中间的完整日期：如果是节假日或周末，排除完整的24小时

LocalDate currentDate = startDate.plusDays(1);

while (currentDate.isBefore(endDate)) {

boolean isCurrentDateHoliday = holidayDates != null && holidayDates.contains(currentDate);

boolean isCurrentDateWeekend = isWeekend(currentDate);

if (isCurrentDateHoliday || isCurrentDateWeekend) {

excludedHours = excludedHours.add(BigDecimal.valueOf(24));

}

currentDate = currentDate.plusDays(1);

}

  

BigDecimal result = totalDuration.subtract(excludedHours);

result = result.compareTo(BigDecimal.ZERO) > 0 ? result : BigDecimal.ZERO;

// 保留1位小数

return result.setScale(1, RoundingMode.HALF_UP);

}

```

  

### 3. 相关服务接口

  

#### 3.1 工作日上下文 DTO - `WorkingDayContextDTO.java`

  

包含工作日计算所需上下文信息：

  

```21:84:tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/track/domain/dto/WorkingDayContextDTO.java

public class WorkingDayContextDTO implements Serializable {

  

private static final long serialVersionUID = 1L;

  

/**

* 国家编码

*/

@Schema(description = "国家编码")

private String countryCode;

  

/**

* 仓库ID

*/

@Schema(description = "仓库ID")

private Long warehouseId;

  

/**

* 时区偏移（小时）

*/

@Schema(description = "时区偏移（小时）")

private Integer timezoneOffset;

  

/**

* 截单时间

*/

@Schema(description = "截单时间")

private LocalTime cutoffTime;

  

/**

* 加班日位图：0无 1周六 2周日 3周六+周日

*/

@Schema(description = "加班日位图：0无 1周六 2周日 3周六+周日")

private Integer overtimeMask;

  

/**

* 周六是否为工作日（加班日）

*/

@Schema(description = "周六是否为工作日（加班日）")

private Boolean saturdayWorking;

  

/**

* 周日是否为工作日（加班日）

*/

@Schema(description = "周日是否为工作日（加班日）")

private Boolean sundayWorking;

  

/**

* 节假日集合

*/

@Schema(description = "节假日集合")

private Set<LocalDate> holidays;

  

/**

* 根据overtimeMask解析周六周日是否工作

*/

public void parseOvertimeMask() {

if (overtimeMask == null) {

overtimeMask = 0;

}

// 位图：1周六 2周日 3周六+周日

this.saturdayWorking = (overtimeMask & 1) == 1;

this.sundayWorking = (overtimeMask & 2) == 2;

}

}

```

  

### 4. 核心逻辑总结

  

1. 工作日判断规则：

- 周一至周五默认为工作日

- 周六/周日根据仓库配置的加班日判断

- 节假日优先排除（优先级最高）

  

2. 排除逻辑：

- 同一天：若为节假日或周末，排除整个时长

- 跨天：分别处理开始日期、结束日期和中间完整日期

- 中间完整日期：若为节假日或周末，排除 24 小时

  

3. 节假日数据来源：

- 通过 `INationalHolidaysService` 查询

- 按国家编码和年份获取节假日集合

  

以上是 tracking 项目中工作日和节假日计算的核心逻辑。




# 260124




## 站点时间转化代码原文
检索项目中计算站点时间的方法，查找与仓库表、冬令时/夏令时相关的代码。


[4 tools called]


查看这些服务的具体实现：


[4 tools called]


查看 `IBaseWarehouseTimeService` 的实现：


[3 tools called]


查看如何根据仓库获取站点信息，并查看使用示例：


[3 tools called]


整理相关代码片段：

## 站点时间计算相关代码展示

### 1. 站点时区偏移服务接口（IStationTimeZoneOffsetService.java）

```1:52:251215-recon/tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/track/service/IStationTimeZoneOffsetService.java
package org.bsq.tms.tracking.modules.track.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.bsq.tms.tracking.modules.track.domain.entity.StationTimeZoneOffset;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 站点时差表 服务接口
 *
 * @author tms
 * @since 2026-01-21
 */
public interface IStationTimeZoneOffsetService extends IService<StationTimeZoneOffset> {

    /**
     * 根据站点查询时差配置
     *
     * @param station 站点
     * @return 站点时差配置
     */
    StationTimeZoneOffset getByStation(String station);

    /**
     * 获取站点时差偏移量（小时）
     * 根据当前日期自动判断使用冬令时还是夏令时
     *
     * @param station 站点
     * @return 时差偏移量（小时），用于从当前时间减去该值得到站点时间
     */
    BigDecimal getTimezoneOffset(String station);

    /**
     * 获取站点时差偏移量（小时）
     * 根据指定日期判断使用冬令时还是夏令时
     *
     * @param station 站点
     * @param dateTime 指定时间（用于判断夏令时/冬令时）
     * @return 时差偏移量（小时），用于从当前时间减去该值得到站点时间
     */
    BigDecimal getTimezoneOffset(String station, LocalDateTime dateTime);

    /**
     * 将系统时间转换为站点本地时间
     *
     * @param systemTime 系统时间
     * @param station 站点
     * @return 站点本地时间
     */
    LocalDateTime convertToStationTime(LocalDateTime systemTime, String station);
}
```

### 2. 站点时区偏移服务实现（StationTimeZoneOffsetServiceImpl.java）

```1:91:251215-recon/tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/track/service/impl/StationTimeZoneOffsetServiceImpl.java
package org.bsq.tms.tracking.modules.track.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bsq.tms.tracking.modules.track.domain.entity.StationTimeZoneOffset;
import org.bsq.tms.tracking.modules.track.mapper.StationTimeZoneOffsetMapper;
import org.bsq.tms.tracking.modules.track.service.IStationTimeZoneOffsetService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 站点时差表 服务实现类
 *
 * @author tms
 * @since 2026-01-21
 */
@Slf4j
@Service
public class StationTimeZoneOffsetServiceImpl extends ServiceImpl<StationTimeZoneOffsetMapper, StationTimeZoneOffset>
        implements IStationTimeZoneOffsetService {

    @Resource
    private StationTimeZoneOffsetMapper stationTimeZoneOffsetMapper;

    @Override
    public StationTimeZoneOffset getByStation(String station) {
        if (StringUtils.isBlank(station)) {
            return null;
        }
        return stationTimeZoneOffsetMapper.selectByStation(station);
    }

    @Override
    public BigDecimal getTimezoneOffset(String station) {
        return getTimezoneOffset(station, LocalDateTime.now());
    }

    @Override
    public BigDecimal getTimezoneOffset(String station, LocalDateTime dateTime) {
        if (StringUtils.isBlank(station)) {
            return BigDecimal.ZERO;
        }

        StationTimeZoneOffset offset = getByStation(station);
        if (offset == null) {
            log.warn("未找到站点时差配置，station={}", station);
            return BigDecimal.ZERO;
        }

        // 根据type字段判断使用冬令时还是夏令时
        // type=1为冬令时，使用st字段；type=2为夏令时，使用dst字段
        Integer type = offset.getType();
        if (type == null) {
            log.warn("站点时差配置的type字段为空，station={}，默认使用冬令时", station);
            return offset.getSt() != null ? offset.getSt() : BigDecimal.ZERO;
        }

        if (type == 1) {
            // 冬令时，使用st字段
            return offset.getSt() != null ? offset.getSt() : BigDecimal.ZERO;
        } else if (type == 2) {
            // 夏令时，使用dst字段
            return offset.getDst() != null ? offset.getDst() : BigDecimal.ZERO;
        } else {
            log.warn("站点时差配置的type字段值无效，station={}，type={}，默认使用冬令时", station, type);
            return offset.getSt() != null ? offset.getSt() : BigDecimal.ZERO;
        }
    }

    @Override
    public LocalDateTime convertToStationTime(LocalDateTime systemTime, String station) {
        if (systemTime == null) {
            return null;
        }

        BigDecimal offset = getTimezoneOffset(station, systemTime);
        if (offset == null || offset.compareTo(BigDecimal.ZERO) == 0) {
            return systemTime;
        }

        // 系统时间减去偏移量得到站点时间
        // offset 为需要减去的小时数
        long offsetMinutes = offset.multiply(BigDecimal.valueOf(60)).longValue();
        return systemTime.minusMinutes(offsetMinutes);
    }

}
```

### 3. 工具类中的时间转换方法（TimeoutCalculator.java）

```97:114:251215-recon/tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/track/util/TimeoutCalculator.java
    /**
     * 将系统时间转换为站点本地时间
     *
     * @param systemTime 系统时间
     * @param stationTimezoneOffset 站点时区偏移量（小时），从系统时间减去该值得到站点时间
     * @return 站点本地时间
     */
    public static LocalDateTime convertToStationTime(LocalDateTime systemTime, BigDecimal stationTimezoneOffset) {
        if (systemTime == null) {
            return null;
        }
        if (stationTimezoneOffset == null || stationTimezoneOffset.compareTo(BigDecimal.ZERO) == 0) {
            return systemTime;
        }
        // 系统时间减去偏移量得到站点时间
        long offsetMinutes = stationTimezoneOffset.multiply(BigDecimal.valueOf(60)).longValue();
        return systemTime.minusMinutes(offsetMinutes);
    }
```

### 4. 使用示例（WarnRuleCheckServiceImpl.java）

```362:376:251215-recon/tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/track/service/impl/WarnRuleCheckServiceImpl.java
        // 3. 获取站点时区偏移量（用于将系统时间转换为站点时间）
        BigDecimal stationTimezoneOffset = null;
        String station = orderDTO.getCountryCode(); // 使用国家编码作为站点
        if (StrUtil.isNotBlank(station)) {
            stationTimezoneOffset = stationTimeZoneOffsetService.getTimezoneOffset(station);
        }

        // 4. 超时计算（带站点时区转换）
        TimeCalculationDTO timeCalc = TimeoutCalculator.calculateTimeout(
                startTime,
                condition.getTimeoutValue(),
                condition.getTimeoutUnit(),
                workingDayContext,
                stationTimezoneOffset
        );
```

### 5. 仓库实体类（BaseWarehouse.java）- 关键字段

```85:89:251215-recon/tracking/tms-tracking-biz/src/main/java/org/bsq/tms/tracking/modules/warehouse/domain/entity/BaseWarehouse.java
    /**
     * 国家二字码
     */
    @Schema(description = "国家二字码")
    private String countryCode;
```

## 复用建议

推荐使用 `IStationTimeZoneOffsetService.convertToStationTime()` 方法：

1. 根据仓库编码获取仓库信息（`BaseWarehouse`）
2. 从仓库信息中获取 `countryCode`（国家二字码，作为站点标识）
3. 调用 `stationTimeZoneOffsetService.convertToStationTime(systemTime, countryCode)` 转换为站点时间

该方法会：
- 自动根据指定时间判断使用冬令时还是夏令时
- 从 `station_time_zone_offset` 表查询时区偏移配置
- 根据 `type` 字段（1=冬令时，2=夏令时）选择使用 `st` 或 `dst` 字段
- 将系统时间减去偏移量得到站点本地时间

如果需要根据仓库编码直接转换，可以封装一个辅助方法：

```java
// 伪代码示例
public LocalDateTime convertToWarehouseStationTime(LocalDateTime systemTime, String warehouseCode) {
    BaseWarehouse warehouse = baseWarehouseService.getByWarehouseCode(warehouseCode);
    if (warehouse == null || StringUtils.isBlank(warehouse.getCountryCode())) {
        return systemTime; // 如果找不到仓库或国家编码，返回原时间
    }
    return stationTimeZoneOffsetService.convertToStationTime(systemTime, warehouse.getCountryCode());
}
```


















## 3

下面是我对你给的两份“方案修改意见”做的**整理合并版**：我会

* ✅ **合并重复点**（把两处重合内容整合成一个“最全的一点”）
* ✅ **不对原始意见内容做任何调整与删除**（所有原话都保留，最多只是合并在一起按主题重排）
* ✅ **检查是否存在冲突点**（最后单独列出）

---

# 方案修改意见整理合并版（去重合并+保留原话）

## 1）`station_time_zone_offset` 的 JOIN / 取值逻辑可能导致站点时间计算错（必须改）

### 修改意见原文汇总（合并后最全版本）

* `station_time_zone_offset` 的 JOIN 方式很可能会让站点时间计算错
* station_time_zone_offset 表结构决定：不应按 tz.type=1/2 两行去 join
* 表结构是：一条记录里同时有 st 和 dst，再用 type 表示当前使用冬/夏令时：
  station, type(1/2), st(冬令时差), dst(夏令时差)
* 所以 SQL 里应该直接取：
  offset_hours = CASE WHEN tz.type=2 THEN tz.dst ELSE tz.st END
* 现在的写法：
  CASE WHEN tz.type=1 THEN tz.st WHEN tz.type=2 THEN tz.dst ...
* 这一点本身没错，但把 tz 当成可能存在多行（type=1、type=2各一行）来写了；在这个表定义下更合理的是：每站点只有一行，type 表示当前启用哪个偏移。
* ✅正确做法（至少要做到其中一种）：
  表结构就是“每站点一行，里面有 st 和 dst 两列”，必须加条件：用 `NOW()` 判断是否处在 DST 区间，然后选 st/dst——不能只看 `type`。

---

## 2）`DATE_SUB(NOW(), INTERVAL (tz.st/dst)*60 MINUTE)` 单位/符号/小数处理不稳定（必须改）

### 修改意见原文汇总（合并后最全版本）

* `DATE_SUB(NOW(), INTERVAL (tz.st/dst)*60 MINUTE)` 的单位/符号不一定正确
* tz.st/tz.dst 是 **小时（可小数）**：`* 60 MINUTE` OK（但仍要确保 MySQL interval 接收小数时行为一致，建议 `ROUND(tz.st*60)`）。
* `DATE_SUB(NOW(), INTERVAL offset*60 MINUTE)`：**必须处理小数小时与取整**
* `st/dst` 是 `decimal(4,1)`，比如 `-5.0`、`8.0`、`5.5` 这类都有可能。MySQL 的 `INTERVAL ... MINUTE` 最稳妥是传整数分钟。
* **把 station_now 统一写成可复用表达式（建议你抽成 XML <sql> 片段）：**

  ```sql
  DATE_SUB(
    NOW(),
    INTERVAL CAST(ROUND(
      COALESCE(CASE WHEN tz.type = 2 THEN tz.dst ELSE tz.st END, 0) * 60
    ) AS SIGNED) MINUTE
  )
  ```
* 注意：这里我保留了你们文档里的“systemTime - offset = stationTime”口径（因此用 DATE_SUB）。如果你们 offset 的定义相反（station - system），那就改成 DATE_ADD。

---

## 3）出库率时间比较 `CONCAT(d.order_assign_date,' 23:59:59')` 有隐患（必须改）

### 修改意见原文汇总（合并后最全版本）

* 出库率用 `CONCAT(d.order_assign_date,' 23:59:59')` 作为时间比较有隐患
* `CONCAT(date,' 23:59:59')` 是字符串，MySQL 会隐式转 datetime，但不够严谨（受 SQL_MODE/字符串解析影响）。
* ✅改成明确的 datetime 表达式：
  `TIMESTAMP(d.order_assign_date, '23:59:59')`
  这样比较更稳。
* Cursor：

  ```sql
  <= CONCAT(d.order_assign_date, ' 23:59:59')
  ```

  建议改成：

  ```sql
  <= TIMESTAMP(d.order_assign_date, '23:59:59')
  ```

  更严谨，不吃 SQL_MODE/隐式转换。

---

## 4）MQ Producer 放在 `TrackingOutboundOrderServiceImpl.updateById()` 不可靠，可能漏发（必须改）

### 修改意见原文汇总（合并后最全版本）

* `verify_date` 的 MQ producer 放在 `TrackingOutboundOrderServiceImpl.updateById()` 里不可靠
* 它的问题不是“能不能跑”，而是**很可能漏发**：

  * 项目里更新 verify_date 的地方未必走 `service.updateById()`（可能是 mapper 自定义 SQL、lambdaUpdate、批量更新、同步任务直写等）
  * 你为了一次 update 还要 `getById()` 查旧值，性能也不优
  * 如果某些更新路径绕过 service，这个 MQ 就完全不触发，`sign_ddl_time` 永远不落库
* ✅更稳的做法：

  * **必须把 producer 放在“真正写 verify_date 的同步/更新点”**（你们最开始就要求“查找 verify_date 更新点”就是这个原因）
  * 找不到就不要用 updateById 兜底式写法，宁可先把更新点定位出来再改
* 4. verify_date 的 Producer 落点：不要放 updateById 兜底（强烈建议改）
* Cursor 把 MQ 发送放到 `TrackingOutboundOrderServiceImpl.updateById()` 里做“前后对比 old/new”，这个**很容易漏发**（因为项目里更新 verify_date 未必都走 updateById）。
* 正确做法是：

  * **在 verify_date 真正落库的同步/更新点发送消息**（你之前让 Cursor “查找 verify_date 更新点”就是为了这个）
  * 如果 verify_date 是从 OMS 同步来的，那 Producer 应该放在“同步写库成功后”的那段代码里，并且 after-commit 发送。

---

## 5）MQ Consumer/Handler 风格可能不符合现有规范，存在启动/ACK/重试问题（必须改）

### 修改意见原文汇总（合并后最全版本）

* MQ Consumer/Handler 的实现风格像“复用任务框架”，符合你们现有 MQ 消费规范
* Cursor 写的：

  * Consumer 用 `ICommonTaskInfoService.invoke(...)`
  * Handler implements `ICustomerCommonService` 返回 `TaskResultVO`
    这套看起来像你们“异步任务导出/导入”那套框架，不一定适用于普通 MQ 消费（而且你这条 MQ 是“业务事件”，不应该强行套任务框架）。
* ✅你需要确认你们项目中**已有 MQ consumer 的标准写法**（比如其他 consumer 直接 @RabbitListener + try/catch + ack/nack），按同风格实现，否则容易：

  * 启动失败（bean 不存在/方法签名不对）
  * ack 逻辑不对导致重复消费或丢消息
* 96H MQ 消费者写法：要对齐你项目现有 Consumer 风格（必须改）
* 你给的 consumer 样例是这样的：

  * `@RabbitListener`
  * `try { handler.invoke(task) } finally { updateLog; basicAck }`
  * **没有** `ICommonTaskInfoService.invoke()` 那套包装
* Cursor 新增的 `TrackingVerifyDateUpdatedConsumer` 用了 `ICommonTaskInfoService` 包一层，这在你项目里大概率会：

  * 依赖不存在/bean 不一致
  * ack 行为不一致
  * 出错时重试策略不一致
* ✅建议：新 Consumer 完全照着 `TrackingLogisticsTrackDetailConsumer` 的结构写（同样手动 ack）。

---

## 6）online_time / online_ddl_time 口径不一致会造成 KPI 系统性误判（必须改）

### 修改意见原文汇总（合并后最全版本）

* online_ddl_time 写入：需要避免“时间口径混乱”（必须改）
* 目前计划在 `TrackingLogisticsTrackDetailHandler` 里做：

  * `detail.setOnlineTime(trackingTime);`（trackingTime 不转站点）
  * 但 `online_ddl_time` 用 `convertToStationTime(outboundTime)` 算出来（转站点）
* 这会导致：**online_time 是系统口径，online_ddl_time 是站点口径**，KPI SQL 再用 `COALESCE(online_time, station_now) <= online_ddl_time` 就会出现系统性误判。
* 这里统一一下口径：站点转化，只有特殊情况需要用到“站点时间”变量的时候，需要把用户点击计算数率时 那一刻 的时间转化成站点时间；其他地方都不需要做站点转化

---

## 7）KPI SQL 复用性与可维护性优化（建议改）

### 修改意见原文汇总（合并后最全版本）

* 每条 KPI SQL 里重复一大段 station_now 计算表达式，建议抽成 `<sql id="stationNowExpr">...</sql>` 复用，避免后续改一次漏两处。

---

## 8）verifyDate 消息体序列化格式建议统一（建议改）

### 修改意见原文汇总（合并后最全版本）

* `verifyDate` 消息体用 `toString()`，解析靠 `LocalDateTime.parse()`：建议统一 ISO 格式或直接传 epochMillis，避免纳秒、格式差异导致 parse 问题。

---

## 9）updateSignDdlTime 的 LIMIT 使用建议（可改可不改）

### 修改意见原文汇总（合并后最全版本）

* `updateSignDdlTime` 用 `LIMIT 1` 可以，但你表上 `tracking_outbound_order_id` 是 unique 的话其实不需要 LIMIT（不过无伤大雅）。

---

# 修改意见冲突检查

下面是我检查到的**潜在冲突点**（不是一定冲突，但两套意见存在口径不一致/需要确认的地方）：

## 冲突点A：站点时区偏移的判断依据（`type` vs `NOW()` 判断 DST）

* 一处意见强调：

  * `offset_hours = CASE WHEN tz.type=2 THEN tz.dst ELSE tz.st END`
    （依赖 `type` 判断当前用 st 还是 dst）
* 另一处意见强调：

  * 必须加条件：用 `NOW()` 判断是否处在 DST 区间，然后选 st/dst——不能只看 `type`。

✅结论：这里存在**判断口径冲突**，需要明确 `type` 字段到底是“当前启用状态”还是“记录类型标识”。如果 `type` 已经是实时维护的当前状态，那么依赖 type 是可行的；如果 type 不是实时状态而只是标记字段，则必须用 NOW() 区间判断。

---

## 冲突点B：站点时间换算公式方向（DATE_SUB vs DATE_ADD）

* 意见中明确写到：

  * “systemTime - offset = stationTime”口径，因此用 DATE_SUB
  * 如果 offset 定义相反（station - system），那就改成 DATE_ADD

✅结论：这不是修改意见冲突，但属于**需要确认基础定义**，否则“算出来的站点 now”会整体偏移方向错误。

---

如果你要把这份整理直接发到评审群里，我也可以帮你把它再压缩成“致命问题/必须改/建议改”三段式版本（不改内容，只做排版）。


























## 2
不建议你“照此直接执行”。Cursor 这版**思路方向对**（用 `COALESCE(完成时间, station_now) <= ddl`），但里面有几处**会直接导致统计不准 / 站点时间口径跑偏 / MQ 触发点不可靠**的问题。下面按“致命问题 → 可优化点”给你结论，你改完再合进去最稳。

---

## 一、致命问题（不改会出错/不准）

### 1）`station_time_zone_offset` 的 JOIN 方式很可能会让站点时间计算错

station_time_zone_offset 表结构决定：不应按 tz.type=1/2 两行去 join

表结构是：一条记录里同时有 st 和 dst，再用 type 表示当前使用冬/夏令时：

station, type(1/2), st(冬令时差), dst(夏令时差)


所以 SQL 里应该直接取：

offset_hours = CASE WHEN tz.type=2 THEN tz.dst ELSE tz.st END

现在的写法：

CASE WHEN tz.type=1 THEN tz.st WHEN tz.type=2 THEN tz.dst ...


这一点本身没错，但把 tz 当成可能存在多行（type=1、type=2各一行）来写了；在这个表定义下更合理的是：每站点只有一行，type 表示当前启用哪个偏移。

✅正确做法（至少要做到其中一种）：

表结构就是“每站点一行，里面有 st 和 dst 两列”，必须加条件：用 `NOW()` 判断是否处在 DST 区间，然后选 st/dst——不能只看 `type`。

---

### 2）`DATE_SUB(NOW(), INTERVAL (tz.st/dst)*60 MINUTE)` 的单位/符号不一定正确

tz.st/tz.dst 是 **小时（可小数）**：`* 60 MINUTE` OK（但仍要确保 MySQL interval 接收小数时行为一致，建议 `ROUND(tz.st*60)`）。

---

### 3）出库率用 `CONCAT(d.order_assign_date,' 23:59:59')` 作为时间比较有隐患

`CONCAT(date,' 23:59:59')` 是字符串，MySQL 会隐式转 datetime，但不够严谨（受 SQL_MODE/字符串解析影响）。

✅改成明确的 datetime 表达式：

* `TIMESTAMP(d.order_assign_date, '23:59:59')`

这样比较更稳。

---

### 5）`verify_date` 的 MQ producer 放在 `TrackingOutboundOrderServiceImpl.updateById()` 里不可靠

它的问题不是“能不能跑”，而是**很可能漏发**：

* 项目里更新 verify_date 的地方未必走 `service.updateById()`（可能是 mapper 自定义 SQL、lambdaUpdate、批量更新、同步任务直写等）
* 你为了一次 update 还要 `getById()` 查旧值，性能也不优
* 如果某些更新路径绕过 service，这个 MQ 就完全不触发，`sign_ddl_time` 永远不落库

✅更稳的做法：

* **必须把 producer 放在“真正写 verify_date 的同步/更新点”**（你们最开始就要求“查找 verify_date 更新点”就是这个原因）
* 找不到就不要用 updateById 兜底式写法，宁可先把更新点定位出来再改

---

### 6）MQ Consumer/Handler 的实现风格像“复用任务框架”，符合你们现有 MQ 消费规范

Cursor 写的：

* Consumer 用 `ICommonTaskInfoService.invoke(...)`
* Handler implements `ICustomerCommonService` 返回 `TaskResultVO`

这套看起来像你们“异步任务导出/导入”那套框架，不一定适用于普通 MQ 消费（而且你这条 MQ 是“业务事件”，不应该强行套任务框架）。

✅你需要确认你们项目中**已有 MQ consumer 的标准写法**（比如其他 consumer 直接 @RabbitListener + try/catch + ack/nack），按同风格实现，否则容易：

* 启动失败（bean 不存在/方法签名不对）
* ack 逻辑不对导致重复消费或丢消息

---

## 二、优化的点

* 每条 KPI SQL 里重复一大段 station_now 计算表达式，建议抽成 `<sql id="stationNowExpr">...</sql>` 复用，避免后续改一次漏两处。
* `verifyDate` 消息体用 `toString()`，解析靠 `LocalDateTime.parse()`：建议统一 ISO 格式或直接传 epochMillis，避免纳秒、格式差异导致 parse 问题。
* `updateSignDdlTime` 用 `LIMIT 1` 可以，但你表上 `tracking_outbound_order_id` 是 unique 的话其实不需要 LIMIT（不过无伤大雅）。



















## 1) KPI 三段 SQL：站点时间 JOIN/计算有问题（必须改）

### 1.1 `station_time_zone_offset` 表结构决定：**不应按 tz.type=1/2 两行去 join**

你给的表结构是：一条记录里同时有 `st` 和 `dst`，再用 `type` 表示当前使用冬/夏令时：

```sql
station, type(1/2), st(冬令时差), dst(夏令时差)
```

所以 SQL 里应该直接取：

* `offset_hours = CASE WHEN tz.type=2 THEN tz.dst ELSE tz.st END`

**Cursor 现在的写法：**

```sql
CASE WHEN tz.type=1 THEN tz.st WHEN tz.type=2 THEN tz.dst ...
```

这一点本身没错，但**它把 tz 当成可能存在多行**（type=1、type=2各一行）来写了；在你这个表定义下更合理的是：**每站点只有一行，type 表示当前启用哪个偏移**。

### 1.2 `DATE_SUB(NOW(), INTERVAL offset*60 MINUTE)`：**必须处理小数小时与取整**

`st/dst` 是 `decimal(4,1)`，比如 `-5.0`、`8.0`、`5.5` 这类都有可能。MySQL 的 `INTERVAL ... MINUTE` 最稳妥是传整数分钟。

**把 station_now 统一写成可复用表达式（建议你抽成 XML <sql> 片段）：**

```sql
DATE_SUB(
  NOW(),
  INTERVAL CAST(ROUND(
    COALESCE(CASE WHEN tz.type = 2 THEN tz.dst ELSE tz.st END, 0) * 60
  ) AS SIGNED) MINUTE
)
```

> 注意：这里我保留了你们文档里的“systemTime - offset = stationTime”口径（因此用 DATE_SUB）。如果你们 offset 的定义相反（station - system），那就改成 DATE_ADD。

### 1.3 出库 ddl 不要用 CONCAT 字符串，改成 TIMESTAMP

Cursor：

```sql
<= CONCAT(d.order_assign_date, ' 23:59:59')
```

建议改成：

```sql
<= TIMESTAMP(d.order_assign_date, '23:59:59')
```

更严谨，不吃 SQL_MODE/隐式转换。

---

## 2) online_ddl_time 写入：需要避免“时间口径混乱”（必须改）

目前计划在 `TrackingLogisticsTrackDetailHandler` 里做：

* `detail.setOnlineTime(trackingTime);`（trackingTime 不转站点）
* 但 `online_ddl_time` 用 `convertToStationTime(outboundTime)` 算出来（转站点）

这会导致：**online_time 是系统口径，online_ddl_time 是站点口径**，KPI SQL 再用 `COALESCE(online_time, station_now) <= online_ddl_time` 就会出现系统性误判。

* 这里统一一下口径：站点转化，只有计算因子出现特殊情况需要用到“站点时间”变量的时候，需要把用户点击计算数率时 那一刻 的时间转化成站点时间；其他地方都不需要做站点转化

---

## 3) 96H MQ 消费者写法：要对齐你项目现有 Consumer 风格（必须改）

你给的 consumer 样例是这样的：

* `@RabbitListener`
* `try { handler.invoke(task) } finally { updateLog; basicAck }`
* **没有** `ICommonTaskInfoService.invoke()` 那套包装 

Cursor 新增的 `TrackingVerifyDateUpdatedConsumer` 用了 `ICommonTaskInfoService` 包一层，这在你项目里大概率会：

* 依赖不存在/bean 不一致
* ack 行为不一致
* 出错时重试策略不一致

✅建议：新 Consumer 完全照着 `TrackingLogisticsTrackDetailConsumer` 的结构写（同样手动 ack）。

---

## 4) verify_date 的 Producer 落点：不要放 updateById 兜底（强烈建议改）

Cursor 把 MQ 发送放到 `TrackingOutboundOrderServiceImpl.updateById()` 里做“前后对比 old/new”，这个**很容易漏发**（因为项目里更新 verify_date 未必都走 updateById）。

正确做法是：

* **在 verify_date 真正落库的同步/更新点发送消息**（你之前让 Cursor “查找 verify_date 更新点”就是为了这个）
* 如果 verify_date 是从 OMS 同步来的，那 Producer 应该放在“同步写库成功后”的那段代码里，并且 after-commit 发送。




























## 0-1
base_warehouse 表名/字段名（仓库编码、国家码字段具体叫啥）以及 verify_date 更新点所在的 service/handler 后，把上面 SQL 的 join 语句和 MQ producer 的落点精确到“项目里的具体类/方法名”

你是资深 Java/MyBatis 开发，请在当前项目中把“及时率KPI（出库率/上网率/96H妥投率）”从 duration 判定改为 “DDL（截止时间）+ COALESCE(完成时间, 站点当前时间)” 判定，并满足：完成时间为空时用站点时间判定是否仍在SLA内。

【现状】
1) KPI service：TrackingOutboundOrderAppServiceImpl.kpi()
- 分母：mapper.countByCondition(queryParam)
- 分子：mapper.countOutboundDuration / countOnlineDuration24h / countSignDuration96h
2) Mapper XML：TrackingOutboundOrderMapper.xml
- countOutboundDuration 使用 d.outbound_duration IS NOT NULL AND d.outbound_duration >= 0
- countOnlineDuration24h 使用 d.online_duration IS NOT NULL AND d.online_duration <= 24
- countSignDuration96h 使用 d.sign_duration IS NOT NULL AND d.sign_duration <= 96
3) 时长计算：
- 出库时长：OrderAssignDateRefreshJob.calculateOutboundDuration(orderAssignDate.atTime(23:59:59) - outboundTime)
- 上网时长/签收时长：TrackingLogisticsTrackDetailHandler 内 calculateDurationHours 和 calculateDurationHoursExcludingHolidays
4) 站点时间转换可复用方法已存在：
- IStationTimeZoneOffsetService.convertToStationTime(systemTime, station)
- TimeoutCalculator.convertToStationTime(systemTime, offset)

【本次约束（必须遵守）】
A. 出库率：不新增ddl字段。出库ddl直接用 order_assign_date 补到 23:59:59（数据库字段不扩充 outbound_ddl_time）。
B. 96H 妥投率：项目无可复用“审核时间->ddl”的链路，新增一个 MQ：当 verify_date 更新后发送消息，consumer 计算 sign_ddl_time 并落库。
C. 不新增“站点时间组件/Facade”，但必须明确在以下位置使用站点时间口径：
- KPI 统计 SQL 需要使用“站点now”参与 COALESCE 判断（聚合统计无法在Java逐行换算，所以SQL层通过 join 仓库/站点offset实现 station_now）。
- TrackingLogisticsTrackDetailHandler 写 online_ddl_time 时、MQ consumer 算 sign_ddl_time 时，需要直接调用 IStationTimeZoneOffsetService.convertToStationTime()。

【数据库变更】
已对 tracking_outbound_order_detail 扩表，仅新增两个字段（已完成）：
- online_ddl_time DATETIME NULL
- sign_ddl_time DATETIME NULL
并加了索引 idx_online_ddl_time / idx_sign_ddl_time

【你需要完成的代码改动】
1) 修改 TrackingOutboundOrderMapper.xml 三个分子统计SQL：
- 出库率分子：达标条件为
  COALESCE(o.outbound_time, station_now) <= (d.order_assign_date 拼接 23:59:59)
- 上网率分子：达标条件为
  o.outbound_time IS NOT NULL
  AND d.online_ddl_time IS NOT NULL
  AND COALESCE(d.online_time, station_now) <= d.online_ddl_time
- 96H分子：达标条件为
  o.verify_date IS NOT NULL
  AND d.sign_ddl_time IS NOT NULL
  AND COALESCE(d.sign_time, station_now) <= d.sign_ddl_time

2) station_now 的SQL实现（必须做到“按站点口径”）：
- 从 o.warehouse_code 关联仓库表 base_warehouse 取 country_code 作为 station
- 关联 station_time_zone_offset 取 offset（type=1取st，type=2取dst）
- station_now = DATE_SUB(NOW(), INTERVAL (offset*60) MINUTE)
注意：SQL中 offset 可能为NULL，要做兜底（offset为0时等于NOW()）

3) 更新 online_ddl_time 写入：
在 TrackingLogisticsTrackDetailHandler 更新 online_time 的分支中：
- 保留原 online_duration 计算
- 新增 online_ddl_time = outbound_time + 24h（自然小时）
- 若需要站点口径，请从 warehouseCode -> countryCode(station) 后，用 stationTimeZoneOffsetService.convertToStationTime() 对 outbound_time/online_time 做站点转换后再生成 ddl（不要新增新组件）。

4) 新增 MQ：verify_date 更新后计算 sign_ddl_time
- 增加一个消息：TRACKING_VERIFY_DATE_UPDATED（名字可按项目规范）
- Producer：在你找到的“verify_date更新写库成功”的位置发送消息（含 trackingOutboundOrderId, warehouseCode, verifyDate）
- Consumer：收到消息后：
  a) 查 warehouseCode -> countryCode(station)
  b) verifyDateStation = convertToStationTime(verifyDate, station)
  c) 查 base_country_holidays 得到 verifyDateStation 到 deadline范围内需要排除的节假日（参考现有签收时长逻辑 nationalHolidaysService.selectByConditions）
  d) 实现 addWorkingHoursExcludingHolidays(start, 96, holidays) 计算出 sign_ddl_time（站点口径）
  e) 更新 tracking_outbound_order_detail.sign_ddl_time

5) 给出你修改/新增的类清单、关键方法签名、以及必要的测试思路（至少列出测试用例：完成时间为空时的达标/不达标；不同站点offset；verify_date为空等）。

【输出要求】
- 先输出每个文件的改动点（用“文件路径 + 修改说明 + 关键代码片段”）
- 再输出测试用例列表


















# 260115





![[Pasted image 20260115194702.png]]

---

## 一、及时率指标总览

及时率包含以下三类统计指标，**均基于“当前查询条件下的所有出库单”进行计算**：

1. 出库率
    
2. 上网率
    
3. 96H 妥投率
    
---

## 二、出库率

### 1. 统计口径

- **出库率**：当前查询条件下所有单据数量作为分母,满足【当天出库】的单量作为分子。分子/分母=出库率（如：90.23%）
    【当天出库】的标准：出库单在订单归属日期内完成出库


- **分母**：  
    当前查询条件下的 **所有出库单数量**
    
- **分子（当天出库）**：  
    满足「**当天出库**」条件的出库单数量
    
- **当天出库定义**：
    
    - 出库单在 **订单归属日期当天完成出库**
		    订单归属日期：tracking_outbound_order_detail表的`order_assign_date` 
		    出库日期：tracking_outbound_order表的outbound_time
		    出库时长<=0：tracking_outbound_order_detail表outbound_duration<=0h
        
    - 即：
        ```
        出库日期 <= 订单归属日期
        ```
- **计算公式**：
    
    ```
    出库率 = 当天出库单量 / 当前条件下所有出库单量
    ```
    

### 2. 展示规则

- 结果 **保留两位小数**
    
- 带 `%` 符号  
    例如：`90.23%`
    

### 3. 交互 / 查询行为

- 修改查询条件 → 出库率 **实时更新**
    
- 查询后 **没有出库单** → 出库率 **显示为空**
    

---

## 三、上网率

- **上网率**：当前查询条件下所有单据数量作为分母,满足【24H上网】的单量作为分子。分子/分母=上网率（如：90.23%）
    【24H上网】的标准：（上网时间-仓库出库时间 ）在24 自然日小时内则达标。
    上网率确定还是按 自然日计算
    上网时间是按In Transit-运输途中，子状态已揽收的时间算

### 1. 统计口径

- **分母**：  
    当前查询条件下的 **所有出库单数量**
    
- **分子（24H 上网）**：  
    满足「**24H 内完成上网**」的出库单数量
    
- **24H 上网定义**：
    
    - 上网时间 − 仓库出库时间
        
    - 在 **24 个自然小时内**完成上网
		    上网时间：tracking_outbound_order_detail表online_time
			仓库出库时间：tracking_outbound_order表的outbound_time 
			上网时长：tracking_outbound_order_detail表online_duration<24h
			sign_duration
			outbound_duration 
        
    - 判断条件：
        
        ```
        上网时间 - 仓库出库时间 ≤ 24H（自然日）
        ```
        
- **计算公式**：
    
    ```
    上网率 = 24H内上网出库单量 / 当前条件下所有出库单量
    ```
    

### 2. 展示规则

- 结果 **保留两位小数**
    
- 带 `%` 符号
    

### 3. 交互 / 查询行为

- 修改查询条件 → 上网率 **实时更新**
    
- 查询后 **没有出库单** → 上网率 **显示为空**
    

---

## 四、96H 妥投率


- **96H妥投率**： 当前查询条件下所有单据数量作为分母,满足【96H妥投】单量作为分子。分子/分母=妥投率（如：90.23%）
    【96H妥投】的标准：（签收时间-订单审核时间）在96个工作日小时内（工作日：普通周一~周五+店铺归属站点在派送期间的的工作日）
    还有那个审核完成时间，麻烦也确认一下
    OMS那边就是拉易仓最新的审核时间，TMS这边会同步更新这个时间
    ![[img_v3_02tu_ab5c9a8b-000a-4f8c-bf23-d72a067c453g.jpg]]


### 1. 统计口径

- **分母**：  
    当前查询条件下的 **所有出库单数量**
    
- **分子（96H 内妥投）**：  
    满足「**96 个工作日小时内完成签收**」的出库单数量
    

### 2. 96H 妥投判定规则

- 判断时间差：
    
    ```
    签收时间 - 订单审核时间 ≤ 96H（工作日小时）
    ```
    
- 签收时间：tracking_outbound_order_detail表的sign_time字段
- 订单审核时间：tracking_outbound_order表的verify_date
- 法定节假日：base_country_holidays表的holidays_year与holidays_day
- 签收时长<96：tracking_outbound_order_detail表的sign_duration<96h
	
- **工作日定义**：
    
    - 普通周一 ～ 周五
        
    - 去除店铺归属站点配置的 **法定节假日**
        
    - 即：以“工作日小时（工作日的24h）”为统计口径，而非自然小时
        

### 3. 计算公式

```
96H妥投率 = 96H内签收出库单量 / 当前条件下所有出库单量
```

### 4. 展示规则

- 结果 带 `%` 符号的数据，**带两位小数**

### 5. 交互 / 查询行为

- 修改查询条件 → 96H 妥投率 **实时更新**
    
- 查询后 **没有出库单** → 96H 妥投率 **显示为空**
    

---

## 五、统一说明（适合写在 PRD / 接口说明）

- 三个指标 **均依赖当前查询条件**
    
- 分母统一为：  
    **当前条件下的所有出库单**
    
- 当分母为 0 时：
    
    - 指标不展示数值
        
    - 不展示 `0%`，而是 **空值**
        

---













- **出库率**：当前查询条件下所有单据数量作为分母,满足【当天出库】的单量作为分子。分子/分母=出库率（如：90.23%）
    【当天出库】的标准：出库单在订单归属日期内完成出库

  

- **上网率**：当前查询条件下所有单据数量作为分母,满足【24H上网】的单量作为分子。分子/分母=上网率（如：90.23%）
    【24H上网】的标准：（上网时间-仓库出库时间 ）在24 自然日小时内则达标。
    上网率确定还是按 自然日计算
    上网时间是按In Transit-运输途中，子状态已揽收的时间算

  

- **96H妥投率**： 当前查询条件下所有单据数量作为分母,满足【96H妥投】单量作为分子。分子/分母=妥投率（如：90.23%）
    【96H妥投】的标准：（签收时间-订单审核时间）在96个工作日小时内（工作日：普通周一~周五+店铺归属站点在派送期间的的工作日）
    还有那个审核完成时间，麻烦也确认一下
    OMS那边就是拉易仓最新的审核时间，TMS这边会同步更新这个时间
    ![[img_v3_02tu_ab5c9a8b-000a-4f8c-bf23-d72a067c453g.jpg]]














下面把你给的 **4 个接口（page / export / tab-count / kpi）**，按「**数据库 → 前端请求参数 → 查询/关联 → 响应/导出字段**」把**映射、查询、转化规则**整理成一套可以直接落地实现/对齐的说明（同时把 Tab 分类/数量、异常标签展示差异、字典映射口径都说清楚）。  
（涉及主表/明细表/异常标签表的结构口径参考你给的设计方案与表结构描述。）

---

## 0. 统一约定（四个接口共用）

### 0.1 核心数据来源与关联关系

- **出库单主表**：`tracking_outbound_order`（简称 **o**）
    
- **出库单明细表**：`tracking_outbound_order_detail`（简称 **d**）
    
    - 关联：`d.tracking_outbound_order_id = o.id`
        
    - 业务口径：**一条出库单主表记录只对应一条明细记录**（你已说明）
        
- **店铺表**：`base_channel_shop`（简称 **s**）
    
    - 关联：`o.shop_code = s.shop_code`
        
- **异常标签表**：`tracking_abnormal_label`（简称 **l**）
    
    - 关联：`l.tracking_outbound_order_id = o.id`（你在第 4 点明确依赖该字段）
        
    - 业务口径：**一条出库单（o.id）可对应多条异常标签记录（l 多行）**
        

> 说明：你贴的 `tracking_outbound_order_detail` DDL 中已包含 `note`、物流/异常状态字段等。

### 0.2 “code / name(text)”显示规则总表

|业务字段|DB 存储|前端请求传参|列表响应/导出展示|映射来源|
|---|---|---|---|---|
|店铺|`o.shop_code`|`shopName`（name）|`shopName`（name）|`s.shop_code -> s.shop_name`（请求 name 需反查 code）|
|出库单类型|`o.outbound_order_type`（item_value）|item_value|item_text|`sys_dict_item(item_value->item_text)`（已有封装方法）|
|异常标签（异常维度）|`l.exception_flag_level1/2`（category_code）|category_code|category_name|`fee_accrual_fee_mapping_category`（EXCEPTION）|
|Tab-异常状态（当前状态）|`d.abnormal_status/sub_status`（category_code）|category_code|category_name|`fee_accrual_fee_mapping_category`（EXCEPTION）|
|Tab-物流状态（当前状态）|`d.logistics_status/sub_status`（category_code）|category_code|category_name|`fee_accrual_fee_mapping_category`（TRACKING）|

> 其中 category 的 code/name 来源你已指定为 `@db-csv/fee_accrual_fee_mapping_category.csv` 的映射（按 categoryType=EXCEPTION/TRACKING）。

---

## 1) /page 尾程轨迹出库单分页查询（字段映射 + 查询逻辑）

### 1.1 查询入参（TrackingOutboundOrderPageRequestDTO）建议拆成 3 类

> 你之前已定：分页查询 POST 参数含 pageNo/pageSize/column/order；另外叠加筛选条件。

#### A. 通用分页/排序

- `pageNo`、`pageSize`
    
- `column`：排序字段（若前端不传或非法，后端兜底）
    
- `order`：`asc/desc`
    

**排序默认口径（建议）**

- 业务更直觉：默认 `o.outbound_time desc`（你之前也要求“按出库时间倒序”）
    

#### B. 主表/明细表直接字段筛选（无需字典转换）

（举例：跟踪号、出库单号、平台订单号、海外仓单号、承运商、运输方式、仓库、渠道、多渠道单、归档状态、时间范围等——你在“多数字段直接对应主表与明细表”里已说明）

- 主表字段筛选：`o.xxx = ? / like ? / between ?`
    
- 明细字段筛选：`d.xxx = ? / between ?`
    

#### C. 需要“name->code”转换后再查库的筛选

1. **店铺名 shopName（前端传 name，DB 存 code）**
    

- 前端：传 `shopName`
    
- 后端：先查 `base_channel_shop` 拿 `shop_code` 列表，再 `o.shop_code in (...)`
    
- 若 shopName 支持模糊：`s.shop_name like ?` → 得到 shop_code 集合
    

2. **异常标签（异常维度）的筛选（前端传 categoryCode）**  
    你在第 4 点提到异常标签用于查询条件/列表/导出：
    

- 前端：传 `exceptionLevel2List`（你前面对话也说“只传选中的最小子级 code 列表”）
    
- 后端：
    
    - 先用 `exceptionLevel2List` 过滤 `tracking_abnormal_label l`（按 `l.exception_flag_level2 in (...)`；如兼容只配置到一级，则也要允许 `l.exception_flag_level1 in (...)`）
        
    - 再把满足的 `l.tracking_outbound_order_id` 回填到主查询：`o.id in (...)`
        
    - 列表展示时再按 `o.id` 批量查回所有标签用于展示（见 1.3）
        

3. **Tab-异常状态 / Tab-物流状态 的筛选（前端传 categoryCode）**
    

- 这两个属于 “当前状态筛选条件”，来自 `tracking_outbound_order_detail d`：
    
    - 异常状态：`d.abnormal_status / d.abnormal_sub_status`
        
    - 物流状态：`d.logistics_status / d.logistics_sub_status`
        
- 前端：传 code（可来自下拉列表）
    
- 后端：按 **sub 优先** 的逻辑筛选（建议口径）
    
    - 如果前端传的是“二级状态 code”：优先匹配子状态字段
        
    - 如果前端传的是“一级状态 code”：匹配一级字段
        

---

### 1.2 列表字段映射（响应 VO：TrackingOutboundOrderResponceVO）

#### 1.2.1 直接映射字段

- “大部分字段都在主表/明细表直接对应”：
    
    - 主表（o）：出库单号、跟踪号、平台订单号、海外仓单号、承运商、运输方式、仓库、渠道、邮编、出库时间、归档状态等
        
    - 明细（d）：订单归属日期、各类时长/时间、轨迹最后更新时间、备注 note 等（`d.note`）
        

#### 1.2.2 店铺名展示（shopName）

- DB：`o.shop_code`
    
- 展示：`s.shop_name`
    
- 列表输出字段：`shopName`
    

> 关键：**请求与响应/导出都是 name，DB 存 code**（你已明确）

#### 1.2.3 出库单类型展示（outboundOrderTypeText）

- DB：`o.outbound_order_type` 存的是 `sys_dict_item.item_value`
    
- 展示：`sys_dict_item.item_text`
    
- 请求：传 `item_value`（用于筛选）
    
- 响应/导出：展示 `item_text`
    
- 你说“已有封装好的方法” → 这里按你项目现有 DictHandler/字典封装去做即可
    

#### 1.2.4 物流状态/异常状态展示字段（用于列表列）

你之前确认过口径（你消息里也提到已改好）：

- `display_logistics_status = COALESCE(d.logistics_sub_status, d.logistics_status)`
    
- `display_abnormal_status = COALESCE(d.abnormal_sub_status, d.abnormal_status)`
    

**展示时要从 code 转 name**

- code：来自 `d.xxx_status`
    
- name：来自 `fee_accrual_fee_mapping_category`（TRACKING / EXCEPTION）
    

---

### 1.3 “异常标签”列表展示规则（与导出不同）

#### 1.3.1 数据来源与批量获取方式（避免 N+1）

列表一页拿到 `o.id` 集合后：

1. 批量查：`select * from tracking_abnormal_label where tracking_outbound_order_id in (...)`
    
2. 结合 `fee_accrual_fee_mapping_category` 把 code → name（一级/二级都要能转）
    
3. 在内存里按 `o.id` 分组聚合，拼回每行 VO
    

> category code/name 映射来自你给的 csv/分类体系。

#### 1.3.2 列表展示：单列“异常标签”（聚合展示）

你要求的规则（按你原文整理成可实现口径）：

- 同一出库单（o.id）可能命中多个异常标签（l 多行）
    
- 展示策略：
    
    1. **优先展示二级标签**：若某条标签存在 `exception_flag_level2`，展示其对应的二级 `categoryName`；否则展示一级 `categoryName`
        
    2. **同一“异常状态类型”下命中多个标签：只保留最后一个（最严重）**
        
        - 这里的“同一异常状态类型”建议理解为 **同一一级异常（level1）** 下可能有多个二级（例如“上网超时”下有超24H/48H/7天）
            
        - “最后一个/最严重”建议按 **规则强弱顺序** 或 **触发时间 trigger_time**（你没明确以哪个字段判断严重程度；如果你们 CSV 的层级编码本身可排序，也可按编码排序）
            
    3. 最终把保留的标签 **拼成一个字符串**（例如用 `、` 连接）塞进 VO 的 `abnormalLabelText`（或你 VO 实际字段名）
        

---

## 2) /export 尾程轨迹出库单导出（与列表差异点重点）

### 2.1 导出请求与查询条件

- 导出使用 `TrackingOutboundOrderExportRequestDTO`
    
- **筛选条件口径应与 /page 完全一致**（同字段、同字典转换、同 Tab 筛选），保证“导出即当前查询结果全集”
    

> 你项目章程也明确导出需异步任务（commonTaskInfo + MQ + EasyExcel）。

### 2.2 导出字段映射

- 直接字段、店铺名、出库单类型、物流/异常状态显示：同 /page（只是输出到 Excel 列）
    

### 2.3 导出：异常标签列“拆分成多个一级表头”

你要求导出与列表**最关键差异**：

- 导出 Excel 中，“异常标签”不再是单列聚合展示，而是拆成 4 个一级异常表头：
    
    - 出库超时
        
    - 上网超时
        
    - 物流停滞
        
    - 签收超时
        

每个表头的展示规则：

1. 仅展示 **该一级异常** 下命中的标签
    
2. 若存在二级标签：仍然 **优先展示二级 categoryName**
    
3. 同一一级异常下若命中多个：只保留最后一个（最严重）
    

实现建议（落地方式）：

- 仍旧是按 `o.id` 批量拿到 `l` 的多行
    
- 先按 `exception_flag_level1` 分组
    
- 每组内部按“严重程度”取 1 条（最后/最严重）
    
- 再把该条映射成 name，填到对应列；未命中则空
    

---

## 3) /tab-count Tab 数量统计（按 Tab 分类口径计数）

### 3.1 Tab 分类：两大系列

你明确 Tab 分类之一为“异常状态系列”，之一为“物流状态系列”，均来自明细表 `d`：

- **异常状态 Tab**
    
    - 来源：`d.abnormal_status` + `d.abnormal_sub_status`
        
    - code→name：`fee_accrual_fee_mapping_category`（EXCEPTION）
        
    - 有子状态 → Tab 支持下拉（一级 Tab + 二级选项）
        
- **物流状态 Tab**
    
    - 来源：`d.logistics_status` + `d.logistics_sub_status`
        
    - code→name：`fee_accrual_fee_mapping_category`（TRACKING）
        
    - 同样支持一级/二级层级展示
        

> 这两个系列的分类体系 code/name 来源仍是你给的 category csv。

### 3.2 tab-count 入参复用 pageRequestDTO

你 controller 里 `tabCount(@RequestBody TrackingOutboundOrderPageRequestDTO request)` 复用了分页 DTO，这里建议约定：

- **tab-count 忽略分页参数**（pageNo/pageSize 不参与计数）
    
- 其余筛选条件全部生效（店铺名/出库类型/时间范围/异常标签筛选/归档状态等）
    

### 3.3 tab-count 输出（TabCountVO）建议字段

（你没贴 TabCountVO 结构，这里按最小必要字段给口径）

- `tabCode`：当前 tab 的 code（一级或二级）
    
- `tabName`：tab 文案（code→name）
    
- `count`：满足筛选条件且落入该 tab 的记录数
    
- （可选）`parentTabCode`：二级 tab 时带上一级，方便前端渲染树
    

计数口径建议（与 /page 一致的“sub 优先”原则）：

- 如果一个单据存在子状态 code，则计入子状态对应 tab
    
- 否则计入一级状态对应 tab
    

---

## 4) /kpi KPI 指标（与筛选条件的关系）

你 controller 里 `kpi(@RequestBody TrackingOutboundOrderPageRequestDTO request)` 也是复用分页 DTO。建议约定：

- KPI 的分母：**按 request 的筛选条件过滤后的单据总数**（忽略分页）
    
- KPI 的分子：在该过滤集合内，再按 KPI 的业务条件做二次过滤（例如“当天出库”“24H上网”等）
    
- KPI 返回 `TrackingKpiVO`：出库率/上网率/（以及你们后续新增的及时率等），这里不展开计算细节，只强调**筛选口径必须跟 /page 完全一致**，避免“列表看的是 A 集合，KPI 算的是 B 集合”
    

---

## 5) 最容易出错的 3 个点（实现时务必对齐）

1. **shopName 的双向映射**
    

- 请求传 name → 先反查 shop_code 再查主表
    
- 响应/导出必须回显 shop_name（不要把 code 透出）
    

2. **异常标签（l 表）是多行，且列表/导出展示规则不同**
    

- 列表：单列聚合 + “同一一级只取最严重”
    
- 导出：拆 4 列（一级异常）+ 每列同样“只取最严重”
    

3. **Tab（当前状态）与 异常标签（规则命中）不是一回事**
    

- Tab-物流/异常状态：来自 `d.logistics_*/abnormal_*`（单条记录只有一个当前状态）
    
- 异常标签：来自 `l.exception_flag_level1/2`（可能多条命中）
    

---

如果你愿意，我也可以基于你项目里现有 VO/DTO 字段名（`TrackingOutboundOrderPageRequestDTO / TrackingOutboundOrderResponceVO / TrackingOutboundOrderExportRequestDTO / TabCountVO / TrackingKpiVO` 这些文件）再把上面每一项“落到**具体字段名级别**”的映射表补全成“可直接丢给 Cursor 写代码”的版本（不写代码，只给字段级 mapping + join + where 口径）。











A. 异常标签“最严重”规则如何定义？

新表 fee_accrual_fee_mapping_category 有 category_level / sort_order

请确认：

是否以 sort_order 最大为最严重？——是

还是以 category_level 深度 + sort_order 组合？——是，有二级标签优先展示二级标签，二级标签按照严重程度（sortorder）来

B. 异常标签/物流状态/异常状态的 code→name 映射

是否全部统一从 fee_accrual_fee_mapping_category 映射？——是

其中 category_type 是否分别使用：

EXCEPTION → 异常标签 / 异常状态——是

TRACKING → 物流状态——是

C. TabCount 的“全部”如何返回？——你看我发给你的原型，用红色框框出来的就是两个tab以及展示对应状态的数量，包括子状态的位置以及数量，我感觉分开发比较好

方案建议：返回 TabCountVO(code="ALL", name="全部")

但你是否需要区分 LOGISTICS/ABNORMAL 两套？

返回两组列表？

还是混在一个列表里？

D. TabCount 主状态与子状态的包含关系

你希望主状态的数量是否包含其所有子状态？——包含，暂定主状态数量仅根据对应主状态字段进行统计（例如主状态“出库超时”tab的数量只等于查询结果中abnormal_status字段是OUTBOUND_TIMEOUT的数量，物流状态同理）

或主状态只统计“没有子状态”的记录？

E. WAITING_QUERY 的子状态编码

csv 中子状态编码是：WAITING_QUERY_NO_TRACKING / WAITING_QUERY_HAS_TRACKING

请确认这些 code 是否就是前端 tabCode 传入值？——确认会传值；请注意， WAITING_QUERY 的主状态与子状态只是根据tracking_outbound_order表的tracking_number是否有值决定，其他状态是根据

































【分析问题】

下面先按你的要求给出**费用映射导入的思路（含关键文件与代码片段）**，再展示**出库单备注导入关键代码**，最后对比差异并给出**待确认的修改方案方向**。

---

## 费用映射导入思路（全链路关键文件+片段）

**1) Controller：创建异步任务 + 传参入 Task**
- 关键点：`TaskCreateVO` 设置 `paramJson`，供 Handler 解析使用  
```174:203:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/accrual/controller/FeeMappingController.java
    @PostMapping("/import")
    public Result<Long> importFeeMapping(
            @Parameter(description = "导入参数", required = true)
            @Valid @RequestBody FeeMappingImportParam param) {
        log.info("接收到费用映射批量导入请求, ossFilePath: {}, originFileName: {}",
                param.getOssFilePath(), param.getOriginFileName());
        try {
            TaskCreateVO taskCreateVO = new TaskCreateVO();
            taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.FEE_MAPPING_IMPORT.build());
            taskCreateVO.setOriginPath(param.getOssFilePath());
            taskCreateVO.setOriginName(param.getOriginFileName());
            taskCreateVO.setParamJson(JSON.toJSONString(param));
            Long taskId = commonTaskInfoService.createTask(taskCreateVO);
            return Result.OK(taskId);
        } catch (Exception e) {
            return Result.error("创建导入任务失败: " + e.getMessage());
        }
    }
```

**2) 入参 DTO：仅携带 OSS 文件与原文件名**  
```1:28:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/accrual/domain/dto/FeeMappingImportParam.java
public class FeeMappingImportParam implements Serializable {
    @NotBlank(message = "OSS文件路径不能为空")
    private String ossFilePath;
    @NotBlank(message = "原始文件名不能为空")
    private String originFileName;
}
```

**3) MQ 消费者：监听导入队列并转发到 Handler**  
```1:39:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/integration/consumer/FeeMappingImportConsumer.java
@RabbitListener(bindings = @QueueBinding(
        value = @Queue(value = MQConstants.FEE_MAPPING_IMPORT_QUEUE, durable = "true"),
        exchange = @Exchange(value = MQConstants.EXCHANGE),
        key = MQConstants.FEE_MAPPING_IMPORT_ROUTING_KEY
))
public void onMessage(@Payload CommonTaskInfo task,
                      Channel channel,
                      @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
    commonTaskInfoService.invoke(channel, deliveryTag, task, feeMappingImportHandler);
}
```

**4) Handler：解析参数 + 解析 Excel + 校验 + 持久化 + 错误文件**  
```56:146:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/integration/consumer/handler/FeeMappingImportHandler.java
public TaskResultVO invoke(CommonTaskInfo task) {
    // 1. 解析参数
    JSON.parseObject(task.getParamJson(), FeeMappingImportParam.class);

    // 2. 解析Excel
    List<FeeMappingImportDTO> dataList = ExcelUtils.parseFeeMappingExcel(task);

    // 3. 校验数据
    validateAllData(dataList);

    // 4. 统计校验结果 + 5. 保存有效数据 + 生成错误文件
    if (failureCount > 0) {
        List<FeeMappingExcelDTO> errorExcelList = convertToExcelDTO(errorDataList);
        errorFilePath = excelHandler.generateAndUploadFile(
                errorExcelList,
                FeeMappingExcelDTO.class,
                task.getOriginName(),
                FeeCommonTaskEnum.FEE_MAPPING_IMPORT.getOssModule()
        );
    }
}
```

**5) Excel 解析：EasyExcel + ExcelDTO → ImportDTO + 行号**  
```131:171:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/common/util/ExcelUtils.java
public static List<FeeMappingImportDTO> parseFeeMappingExcel(CommonTaskInfo task) {
    InputStream is = aliOssHandler.downloadInputStream(task.getOriginPath());
    List<FeeMappingImportDTO> result = new ArrayList<>();
    AtomicInteger rowCounter = new AtomicInteger(1);

    PageReadListener<FeeMappingExcelDTO> dataListener = new PageReadListener<>(dataList -> {
        for (FeeMappingExcelDTO excelDTO : dataList) {
            excelDTO.setRowIndex(rowCounter.incrementAndGet());
            FeeMappingImportDTO importDTO = excelDTO.toImportDTO();
            importDTO.trimAllTextFields();
            result.add(importDTO);
        }
    });

    EasyExcelFactory.read(is, FeeMappingExcelDTO.class, dataListener)
            .sheet()
            .headRowNumber(1)
            .doRead();
    return result;
}
```

**6) ExcelDTO：含“错误原因”列（导出错误文件）**  
```21:105:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/accrual/domain/dto/FeeMappingExcelDTO.java
@ExcelProperty(value = "*易仓服务商", index = 0)
private String spName;
// ...
@ExcelProperty(value = "错误原因", index = 9)
private String errorMessage;

public FeeMappingImportDTO toImportDTO() { ... }
```

**7) ImportDTO：错误收集为 List 并拼接输出**  
```15:161:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/accrual/domain/dto/FeeMappingImportDTO.java
private List<String> errors = new ArrayList<>();
public void addError(String error) { this.errors.add(error); }
public boolean hasErrors() { return !errors.isEmpty(); }
public String getErrorMessage() { return String.join("; ", errors); }
```

---

## 出库单备注导入关键代码（现状）

**1) Controller：创建任务，但未设置 `paramJson`**  
```87:106:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/tracking/controller/TrackingOutboundOrderController.java
@PostMapping("/note/import")
public Result<Long> importNote(
        @Parameter(description = "导入请求参数", required = true)
        @Valid @RequestBody TrackingNoteImportRequestDTO request) {
    TaskCreateVO taskCreateVO = new TaskCreateVO();
    taskCreateVO.setTaskDefinition(FeeCommonTaskEnum.TRACKING_NOTE_IMPORT.build());
    taskCreateVO.setOriginPath(request.getOssFilePath());
    taskCreateVO.setOriginName(request.getOriginFileName());
    Long taskId = commonTaskInfoService.createTask(taskCreateVO);
    return Result.OK(taskId);
}
```

**2) 入参 DTO：同样仅 OSS + 原文件名**  
```1:27:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/tracking/domain/dto/TrackingNoteImportRequestDTO.java
public class TrackingNoteImportRequestDTO implements Serializable {
    @NotBlank(message = "OSS文件路径不能为空")
    private String ossFilePath;
    @NotBlank(message = "原始文件名不能为空")
    private String originFileName;
}
```

**3) MQ 消费者：监听导入队列**  
```29:41:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/integration/consumer/TrackingNoteImportConsumer.java
@RabbitListener(bindings = @QueueBinding(
        value = @Queue(value = MQConstants.TRACKING_NOTE_IMPORT_QUEUE, durable = "true"),
        exchange = @Exchange(value = MQConstants.EXCHANGE),
        key = MQConstants.TRACKING_NOTE_IMPORT_ROUTING_KEY
))
public void onMessage(@Payload CommonTaskInfo task,
                      Channel channel,
                      @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
    commonTaskInfoService.invoke(channel, deliveryTag, task, trackingNoteImportHandler);
}
```

**4) Handler：直接 `readAllExcel` + 单字段 errorReason**  
```62:209:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/integration/consumer/handler/TrackingNoteImportHandler.java
List<TrackingNoteImportDTO> allDataList = readExcelData(task);
// ...
int updated = trackingNoteMapper.updateNote(detailId, note);
// ...
String ossUrl = excelHandler.generateAndUploadFile(
        errorList,
        TrackingNoteImportDTO.class,
        task.getOriginName(),
        FeeCommonTaskEnum.TRACKING_NOTE_IMPORT.getOssModule()
);
```

**5) ImportDTO：Excel 注解 + 单字段错误原因**  
```16:53:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/tracking/domain/dto/TrackingNoteImportDTO.java
@ExcelProperty(value = "*跟踪号", index = 0)
private String trackingNumber;

@ExcelProperty(value = "*店铺", index = 1)
private String shopName;

@ExcelProperty(value = "错误原因", index = 3)
private String errorReason;
```

**6) Mapper：根据 trackingNumber+shopCode 定位明细ID**
```43:53:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/tracking/mapper/xml/TrackingNoteMapper.xml
<select id="selectTrackingShopToDetailIdMap" resultType="java.util.HashMap">
    SELECT CONCAT(o.tracking_number, '::', o.shop_code) AS `key`,
           d.id AS `value`
      FROM tracking_outbound_order o
      JOIN tracking_outbound_order_detail d 
        ON o.id = d.tracking_outbound_order_id
     WHERE o.tracking_number IN
           <foreach collection="trackingNumbers" item="tn" open="(" separator="," close=")">
               #{tn}
           </foreach>
</select>
```

---

## 主要差别（对齐点）

- **任务参数传递**：费用映射在 Controller 写入 `paramJson` 并在 Handler 解析；出库单备注没有 `paramJson`，Handler 也不解析。  
  `FeeMappingController` 与 `TrackingOutboundOrderController` 的差别见：  
  ```174:193:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/accrual/controller/FeeMappingController.java
  taskCreateVO.setParamJson(JSON.toJSONString(param));
  ```
  ```87:100:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/tracking/controller/TrackingOutboundOrderController.java
  taskCreateVO.setOriginPath(request.getOssFilePath());
  ```

- **Excel 解析方式**：费用映射使用 `ExcelUtils.parseFeeMappingExcel`（EasyExcel + ExcelDTO + rowIndex + trim）；出库单备注直接 `ExcelHandler.readAllExcel`，缺少 ExcelDTO 层。  
  ```131:165:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/common/util/ExcelUtils.java
  EasyExcelFactory.read(is, FeeMappingExcelDTO.class, dataListener)...
  ```

- **错误收集模型**：费用映射用 `errors List` + `errorMessage`，出库单备注仅 `errorReason` 单字段。  
  ```98:120:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/accrual/domain/dto/FeeMappingImportDTO.java
  private List<String> errors = new ArrayList<>();
  ```
  ```42:47:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/modules/tracking/domain/dto/TrackingNoteImportDTO.java
  private String errorReason;
  ```

- **错误文件生成**：费用映射用 `FeeMappingExcelDTO` 导出，且错误字段来自 `errorMessage`；出库单备注直接导出 `TrackingNoteImportDTO`。  
  ```124:130:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/integration/consumer/handler/FeeMappingImportHandler.java
  excelHandler.generateAndUploadFile(errorExcelList, FeeMappingExcelDTO.class, ...)
  ```
  ```188:193:tms-fee/tms-fee-biz/src/main/java/org/bsq/tms/fee/integration/consumer/handler/TrackingNoteImportHandler.java
  excelHandler.generateAndUploadFile(errorList, TrackingNoteImportDTO.class, ...)
  ```

- **校验/去重策略**：费用映射通过 `deduplicateImportData` 覆盖式去重；出库单备注是“重复报错”，这会影响对齐策略。

- **冗余/不一致点（主动发现）**：
  - `TrackingNoteImportHandler.loadTrackingShopToDetailIdMap` 入参里 `shopNameToCodeMap` 没有使用，属于冗余参数（可简化）。
  - 费用映射已拆分 `ExcelDTO` 与 `ImportDTO`；出库单备注仍使用单 DTO 复用导入+错误导出，设计不一致。

---

## 出库单备注导入对齐“费用映射导入”的修改方向（待确认）

为完全对齐费用映射导入风格，可能需要以下方向调整（**需要你确认选择**）：

1) **是否引入 `TrackingNoteExcelDTO`，并拆分 Import/Excel DTO**  
- 对齐费用映射的“ExcelDTO + ImportDTO + errors list”的模型  
- 这样错误导出与模板生成更统一

2) **是否在 Controller 里补 `paramJson`，并在 Handler 解析**  
- 费用映射已固定这一风格  
- 出库单备注可补齐以保持一致（即使当前 param 只有 oss 路径）

3) **错误文件命名/字段是否要与费用映射一致**  
- 费用映射：错误文件字段来自 `errorMessage`，文件名使用 `originName`  
- 备注导入：目前直接输出 `errorReason` 列并从 OSS 解析文件名  
- 是否统一行为？

4) **Excel 解析方式是否统一到 `ExcelUtils`**  
- 对齐费用映射的 EasyExcel 解析 + 行号 + trim  
- 需要新增 `parseTrackingNoteExcel(...)` 或复用现有工具

---

### 我需要你确认的关键决策

1. **要不要引入 `TrackingNoteExcelDTO` 并拆分 DTO？**  
2. **要不要在出库单备注导入里增加 `paramJson` 并解析？**  
3. **错误文件的字段与命名是否必须与费用映射完全一致？**  
4. **重复数据处理策略：维持“重复报错”还是改成“覆盖去重”？**

你确认这些后，我再进入【制定方案】，把“具体改哪些文件、怎么改”写清楚。



# 260114




## 【分析问题】

### 一、服务商信息（倍思奇服务商）导入链路

#### 1. 文件清单
- **Controller**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/supplier/controller/BaseBestqiSupplierController.java`
- **Handler**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/integration/mq/handler/ImportEcSupplierHandler.java`
- **DTO**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/supplier/domain/dto/EcSupplierImportDTO.java`
- **任务枚举**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/common/constants/task/BaseCommonTaskEnum.java`
- **文件服务**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/file/controller/FileController.java`

#### 2. 关键代码

**Controller层 - 创建导入任务**:
```404:422:tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/supplier/controller/BaseBestqiSupplierController.java
@PostMapping("/import/ecSupplier")
public Result<Long> createEcSupplierImportTask(@Validated @RequestBody EcSupplierImportVO importVO) {
    log.info("接收易仓服务商批量关联导入请求, ossFilePath: {}, originFileName: {}", 
            importVO.getOssFilePath(), importVO.getOriginFileName());
    try {
        // 构建TaskCreateVO
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(BaseCommonTaskEnum.EC_SUPPLIER_IMPORT.build());
        taskCreateVO.setOriginPath(importVO.getOssFilePath());
        taskCreateVO.setOriginName(importVO.getOriginFileName());
        // 调用tms-common的createTask服务
        Long taskId = commonTaskInfoService.createTask(taskCreateVO);
        log.info("易仓服务商批量关联导入任务创建成功, taskId: {}", taskId);
        return Result.OK(taskId);
    } catch (Exception e) {
        log.error("创建易仓服务商批量关联导入任务失败", e);
        return Result.error("创建导入任务失败: " + e.getMessage());
    }
}
```

**Handler层 - 处理导入**:
```65:172:tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/integration/mq/handler/ImportEcSupplierHandler.java
@Override
public TaskResultVO invoke(CommonTaskInfo task) {
    TaskResultVO.TaskResultVOBuilder builder = TaskResultVO.builder();
    List<EcSupplierImportDTO> errorList = new ArrayList<>();
    int successCount = 0;
    int totalCount = 0;

    try {
        // 1. 读取OSS文件
        List<EcSupplierImportDTO> allDataList = getEcSupplierImportDTOs(task);
        totalCount = allDataList.size();
        log.info("共读取到{}条数据", totalCount);

        // 2. 验证必填字段并分组
        Map<String, List<EcSupplierImportDTO>> dataMap = new LinkedHashMap<>();
        for (EcSupplierImportDTO data : allDataList) {
            // 校验倍思奇服务商名称是否为空
            if (StrUtil.isBlank(data.getBestqiSupplierName())) {
                data.setErrorReason("倍思奇服务商名称不能为空");
                errorList.add(data);
                continue;
            }

            // 按倍思奇服务商名称分组
            String supplierName = data.getBestqiSupplierName();
            dataMap.computeIfAbsent(supplierName, k -> new ArrayList<>()).add(data);
        }

        log.info("有效数据{}条，涉及{}个倍思奇服务商", dataMap.values().stream().mapToInt(List::size).sum(), dataMap.size());

        // 3. 按倍思奇服务商分组处理
        for (Map.Entry<String, List<EcSupplierImportDTO>> entry : dataMap.entrySet()) {
            String bestqiSupplierName = entry.getKey();
            List<EcSupplierImportDTO> supplierDataList = entry.getValue();

            try {
                // 查询倍思奇服务商是否存在（使用 LIMIT 1 处理重复数据）
                LambdaQueryWrapper<BaseBestqiSupplier> supplierWrapper = new LambdaQueryWrapper<>();
                supplierWrapper.eq(BaseBestqiSupplier::getFullName, bestqiSupplierName)
                        .eq(BaseBestqiSupplier::getIsDeleted, YesNoEnum.NO.getCode())
                        .last("LIMIT 1");
                BaseBestqiSupplier bestqiSupplier = bestqiSupplierMapper.selectOne(supplierWrapper);

                if (bestqiSupplier == null) {
                    // 倍思奇服务商不存在，该组所有数据都失败
                    for (EcSupplierImportDTO importData : supplierDataList) {
                        importData.setErrorReason("倍思奇服务商名称不正确");
                        errorList.add(importData);
                    }
                    continue;
                }

                // 处理该倍思奇服务商的易仓服务商关联
                int processed = processBestqiSupplierBindings(
                        bestqiSupplier,
                        supplierDataList,
                        errorList
                );
                successCount += processed;

            } catch (Exception e) {
                log.error("处理倍思奇服务商[{}]的导入数据失败", bestqiSupplierName, e);
                for (EcSupplierImportDTO importData : supplierDataList) {
                    importData.setErrorReason("处理失败：" + e.getMessage());
                    errorList.add(importData);
                }
            }
        }

        // 4. 生成错误文件（如果有错误）并设置最终状态
        int failureCount = errorList.size();
        log.info("准备设置任务状态 - 总数：{}, 成功：{}, 失败：{}", totalCount, successCount, failureCount);
        
        if (!errorList.isEmpty()) {
            String ossUrl = excelHandler.generateAndUploadFile(errorList, EcSupplierImportDTO.class, task.getOriginName(), BaseCommonTaskEnum.EC_SUPPLIER_IMPORT.getOssModule());
            builder.targetFileName(ossUrl.substring(ossUrl.lastIndexOf(File.separator) + 1));
            builder.targetPath(ossUrl);

            // 判断：如果错误数 = 总数，说明全部失败
            if (failureCount == totalCount) {
                builder.taskStatusEnum(TaskStatusEnum.FAILED);
                builder.reason(String.format("导入失败：全部%d条数据校验失败", totalCount));
                log.warn("易仓服务商关联全部失败：总数={}, 全部失败", totalCount);
            } else {
                builder.taskStatusEnum(TaskStatusEnum.PARTIAL_SUCCESS);
                log.info("易仓服务商关联部分成功：总数={}, 成功={}, 失败={}", totalCount, successCount, failureCount);
            }
        } else {
            // 全部成功
            builder.taskStatusEnum(TaskStatusEnum.COMPLETED);
            log.info("易仓服务商关联全部成功：总数={}, builder状态={}", totalCount, TaskStatusEnum.COMPLETED);
        }
        log.info("易仓服务商关联完成：总数={}, 成功={}, 失败={}, 最终状态={}", 
                totalCount, successCount, failureCount, 
                errorList.isEmpty() ? "COMPLETED" : (failureCount == totalCount ? "FAILED" : "PARTIAL_SUCCESS"));

    } catch (Exception e) {
        log.error("易仓服务商关联失败, taskId: {}", task.getId(), e);
        String message = StringUtils.isNotBlank(e.getMessage()) ? e.getMessage() : "导入失败";
        message = message.length() > 500 ? message.substring(0, 500) : message;
        builder.reason(message);
        builder.taskStatusEnum(TaskStatusEnum.FAILED);
    }
    
    TaskResultVO result = builder.build();
    log.info("返回任务结果 - taskId: {}, status: {}", task.getId(), result.getTaskStatusEnum());
    return result;
}
```

**读取Excel文件**:
```191:195:tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/integration/mq/handler/ImportEcSupplierHandler.java
private List<EcSupplierImportDTO> getEcSupplierImportDTOs(CommonTaskInfo task) {
    List<EcSupplierImportDTO> ecSupplierImportDTOList = excelHandler.readAllExcel(task.getOriginPath(), EcSupplierImportDTO.class);
    return ecSupplierImportDTOList.stream().peek(this::trimAllFields).filter(data -> !(StrUtil.isBlank(data.getBestqiSupplierName())
            && StrUtil.isBlank(data.getEcSupplierName()))).collect(Collectors.toList());
}
```

#### 3. 完整调用链路

```
前端流程：
1. 获取STS Token
   GET /file/oss/getSTSToken
   → 返回临时凭证（accessKeyId, accessKeySecret, securityToken, bucket）

2. 前端直传Excel到OSS
   使用STS凭证直接上传到OSS，获取 ossFilePath

3. 创建导入任务
   POST /bestqiSupplier/import/ecSupplier
   Request Body: {
     "ossFilePath": "oss://bucket/...",
     "originFileName": "易仓服务商关联导入.xlsx"
   }
   → 返回 taskId

4. 跳转任务中心
   前端使用 taskId 跳转到任务中心查看进度

后端流程：
5. Controller创建任务
   BaseBestqiSupplierController.createEcSupplierImportTask()
   → 构建 TaskCreateVO
   → 调用 commonTaskInfoService.createTask()
   → 自动发送MQ消息

6. MQ消费者接收消息
   Consumer监听 routingKey: EC_SUPPLIER_IMPORT_ROUTING_KEY
   → 调用 ImportEcSupplierHandler.invoke()

7. Handler处理导入
   ImportEcSupplierHandler.invoke()
   → excelHandler.readAllExcel() 读取OSS文件
   → 数据校验和分组
   → 业务处理（关联易仓服务商）
   → excelHandler.generateAndUploadFile() 生成错误文件（如有）
   → 更新任务状态（COMPLETED/PARTIAL_SUCCESS/FAILED）

8. 任务中心查询
   前端通过 taskId 查询任务状态和结果
   → 如有错误文件，显示下载链接
```

---

### 二、服务商渠道导入链路

#### 1. 文件清单
- **Controller**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/shipping/controller/BaseShippingMethodController.java`
- **Handler**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/integration/mq/handler/ImportShippingMethodCarrierHandler.java`
- **DTO**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/shipping/domain/dto/ChannelCarrierImportDTO.java`
- **VO**: `tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/shipping/domain/vo/ShippingMethodCarrierImportVO.java`

#### 2. 关键代码

**Controller层 - 创建导入任务**:
```275:295:tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/shipping/controller/BaseShippingMethodController.java
@PostMapping("/import/upload")
public Result<Long> createImportTask(@Validated @RequestBody ShippingMethodCarrierImportVO importVO) {
    log.info("接收渠道承运商映射导入请求, ossFilePath: {}, originFileName: {}",
        importVO.getOssFilePath(), importVO.getOriginFileName());
    try {
        // 构建TaskCreateVO
        TaskCreateVO taskCreateVO = new TaskCreateVO();
        taskCreateVO.setTaskDefinition(BaseCommonTaskEnum.SHIPPING_METHOD_MAPPING.build());
        taskCreateVO.setOriginPath(importVO.getOssFilePath());
        taskCreateVO.setOriginName(importVO.getOriginFileName());
        // 调用tms-common的createTask服务
        Long taskId = commonTaskInfoService.createTask(taskCreateVO);
        log.info("渠道承运商映射导入任务创建成功, taskId: {}", taskId);
        return Result.OK(taskId);
    } catch (Exception e) {
        log.error("创建渠道承运商映射导入任务失败", e);
        return Result.error("创建导入任务失败: " + e.getMessage());
    }
}
```

**Handler层 - 读取Excel**:
```350:360:tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/integration/mq/handler/ImportShippingMethodCarrierHandler.java
private Map<String, ChannelCarrierImportDTO> getStringChannelCarrierImportDTOMap(CommonTaskInfo task) {
    List<ChannelCarrierImportDTO> channelCarrierImportDTOsList = excelHandler.readAllExcel(task.getOriginPath(), ChannelCarrierImportDTO.class);
    Set<String> smCodeSet = new HashSet<>();
    // 3. 读取所有数据并去重（多行重复按最后1条）
    Map<String, ChannelCarrierImportDTO> dataMap = new LinkedHashMap<>();
    channelCarrierImportDTOsList.stream().filter(s -> {
        trimAllFields(s);
        return smCodeSet.add(s.getSmCode() + "::" + s.getCarrierCode());
    }).forEach(s -> dataMap.put(s.getSmCode(), s));
    return dataMap;
}
```

#### 3. 完整调用链路

```
前端流程：
1. 获取STS Token
   GET /file/oss/getSTSToken

2. 前端直传Excel到OSS
   获取 ossFilePath

3. 创建导入任务
   POST /shippingMethod/import/upload
   Request Body: {
     "ossFilePath": "oss://bucket/...",
     "originFileName": "渠道承运商映射导入.xlsx"
   }
   → 返回 taskId

4. 跳转任务中心
   前端使用 taskId 跳转到任务中心

后端流程：
5. Controller创建任务
   BaseShippingMethodController.createImportTask()
   → 构建 TaskCreateVO (routingKey: SHIPPING_METHOD_MAPPING_ROUTING_KEY)
   → 调用 commonTaskInfoService.createTask()
   → 自动发送MQ消息

6. MQ消费者接收消息
   Consumer监听 routingKey: SHIPPING_METHOD_MAPPING_ROUTING_KEY
   → 调用 ImportShippingMethodCarrierHandler.invoke()

7. Handler处理导入
   ImportShippingMethodCarrierHandler.invoke()
   → excelHandler.readAllExcel() 读取OSS文件
   → 数据校验（运输方式代码、承运商等）
   → 批量更新承运商绑定
   → excelHandler.generateAndUploadFile() 生成错误文件（如有）
   → 更新任务状态
```

---

### 三、模板下载

#### 关键代码

**获取STS Token**:
```40:62:tms-base/tms-base-biz/src/main/java/org/bsq/tms/base/modules/file/controller/FileController.java
@Operation(summary = "获取临时STS", description = "测试临时STS", operationId = "getSTSToken")
@GetMapping("/oss/getSTSToken")
public Result<StsTokenVO> getSTSToken() {
    log.info("获取getSTSToken");
    try {
        StsTokenVO stsTokenVO = (StsTokenVO) redisUtil.get(RedisKeys.OSS_STS_TOKEN);
        if (Objects.nonNull(stsTokenVO)) {
            return Result.ok(stsTokenVO);
        }
        OssConfigEntity config = IOss.getOssConfigEntity(oss.getBucket());
        Long duration = config.ramRoleDurationSecond();
        AssumeRoleResponse assumeRoleResponse = aliOssHandler.getAssumeRole();
        AssumeRoleResponse.Credentials credentials = assumeRoleResponse.getCredentials();
        stsTokenVO = new StsTokenVO(credentials.getSecurityToken(), credentials.getAccessKeySecret(), credentials.getAccessKeyId(), credentials.getExpiration(), oss.getBucket());
        redisUtil.set(RedisKeys.OSS_STS_TOKEN, stsTokenVO, duration - 300L);
        return Result.OK(stsTokenVO);

    } catch (Exception e) {
        String errorMessage = "STS token测试失败: " + e.getMessage();
        log.error(errorMessage, e);
        return Result.error(errorMessage);
    }
}
```

#### 模板下载流程

```
模板下载（前端生成）：
1. 前端根据DTO的@ExcelProperty注解生成Excel模板
   - 使用 EasyExcel 根据 DTO 类生成空模板
   - 例如：EcSupplierImportDTO 有 @ExcelProperty(value = "*倍思奇服务商名称", index = 0)
   - 前端生成包含表头的空Excel文件

2. 用户下载模板
   前端提供"下载模板"按钮，直接下载生成的Excel文件

注意：从代码中看，后端没有提供专门的模板下载接口，
前端根据DTO的@ExcelProperty注解动态生成模板。
```

---

### 四、跳转导入中心逻辑

```
任务中心跳转：
1. Controller返回taskId后，前端跳转到任务中心页面
   → 任务中心URL: /task/query?taskId={taskId}

2. 任务中心查询任务状态
   → 调用任务中心接口查询任务详情
   → 显示任务状态（处理中/已完成/部分成功/失败）
   → 如有错误文件，显示下载链接

3. 错误文件下载
   → 从任务结果中获取 targetPath (OSS路径)
   → 前端通过OSS路径下载错误文件
```

---

### 五、核心组件说明

1. **ExcelHandler**: 
   - `readAllExcel()`: 从OSS读取Excel并解析为DTO列表
   - `generateAndUploadFile()`: 生成错误文件并上传到OSS

2. **ICommonTaskInfoService**:
   - `createTask()`: 创建任务并发送MQ消息

3. **TaskDefinition**:
   - 包含 routingKey、menu、taskType、taskName、operateType

4. **BaseCommonTaskEnum**:
   - 定义任务枚举，包含 routingKey 和 OSS 模块路径

---

以上为服务商渠道和服务商信息的导入与模板下载链路。需要我继续实现尾程轨迹备注的导入功能吗？




下面内容是**严格面向开发的《导入备注》需求明细说明**，只描述**做什么、做到什么程度、什么情况算成功/失败**，**不涉及任何代码实现方式或技术选型建议**，可以直接作为开发/联调/测试的统一依据。

---

# 一、功能概述

## 功能名称

**尾程轨迹 – 导入备注（批量导入）**

## 功能目的

支持用户通过 Excel 文件，**批量为尾程轨迹出库单写入或更新备注信息**，在保证数据准确性的前提下，支持**部分成功导入**，并对失败数据提供**明确、可定位的错误反馈**。

---

# 二、功能入口与使用场景

## 页面入口

* 尾程轨迹列表页
* 操作按钮：**导入备注**

## 关联已有能力

* 单条备注查看：`GET /note/get`
* 单条备注更新：`PUT /note`
* 批量导入是对上述能力的**批量化补充**，不影响其原有行为

---

# 三、导入模板规范

## 3.1 模板获取

* 支持用户下载标准 Excel 模板
* 模板字段名称、顺序不可修改

## 3.2 模板字段定义

| 字段名 | 是否必填 | 说明                  |
| --- | ---- | ------------------- |
| 跟踪号 | 是    | 尾程轨迹的物流跟踪号          |
| 店铺  | 是    | 店铺名称（需与系统中店铺名称完全一致） |
| 备注  | 否    | 备注内容，最大 500 字符      |

## 3.3 业务唯一性规则

* 系统以 **「跟踪号 + 店铺」** 作为唯一业务定位条件
* 每一行数据必须能通过该组合定位到**唯一一条尾程轨迹记录**

---

# 四、文件上传与校验要求

## 4.1 文件类型校验

* 仅支持 `.xls`、`.xlsx` 格式
* 文件类型不符合要求时：

  * 上传失败
  * 需给出明确提示

---

# 五、导入处理模式

## 5.1 执行方式

* 导入为**异步处理**
* 提交后提示：

  > 数据导入中，大概需要 1～5 分钟，请稍后在【导入中心 / 消息中心】查看结果

## 5.2 导入策略

* **支持部分导入成功**
* 单行失败不影响其他行
* 所有行均需参与校验并生成结果

---

# 六、数据校验与处理规则（核心）

以下校验规则 **逐行生效**，每一行独立判断：

---

## 6.1 跟踪号校验

### 校验规则

* 跟踪号不能为空
* 跟踪号必须存在
* 必须能在系统中定位到尾程轨迹出库单记录

### 校验失败处理

* 本行导入失败
* 错误报告中提示：

> **跟踪号不正确**

---

## 6.2 店铺校验

### 校验规则

* 店铺不能为空
* 店铺名称必须存在
* 店铺必须与该跟踪号所属记录匹配

### 校验失败处理

* 本行导入失败
* 错误报告中提示：

> **店铺名称不正确**

---

## 6.3 文件内重复校验

### 校验规则

* 同一 Excel 文件中，**跟踪号 + 店铺** 不允许重复出现

### 校验失败处理

* 本行导入失败
* 错误报告中提示：

> **与第 N 行数据重复**

---

## 6.4 备注内容规则

### 备注长度

* 最大长度：500 字符
* 超出部分处理方式：

  * 导入成功
  * 超出字符自动截断

---

## 6.5 与系统已有备注的关系

### 场景一：系统中已存在备注，导入文件中备注非空

* 行为：**覆盖系统原有备注**
* 导入结果：成功

### 场景二：系统中已存在备注，导入文件中备注为空

* 行为：**用空值覆盖原备注**
* 导入结果：成功

---

## 6.6 最大导入行数限制

### 校验规则

* 单次导入文件最大支持 **5000 行**

### 超出处理方式

* 超出部分不参与导入
* 超出行自动截断
* 导入整体仍视为成功

---

# 七、导入结果与错误反馈

## 7.1 成功数据

* 校验通过的数据：

  * 成功写入或更新备注
  * 不出现在错误报告中

---

## 7.2 错误报告生成规则

### 错误报告字段

| 字段名  | 说明     |
| ---- | ------ |
| 跟踪号  | 原始导入值  |
| 店铺   | 原始导入值  |
| 备注   | 原始导入值  |
| 错误原因 | 明确失败原因 |

### 错误原因枚举（固定文案）

| 场景    | 错误原因文案     |
| ----- | ---------- |
| 跟踪号无效 | 跟踪号不正确     |
| 店铺无效  | 店铺名称不正确    |
| 文件内重复 | 与第 N 行数据重复 |

---

## 7.3 错误报告行为

* 若存在失败数据：

  * 支持下载错误报告 Excel
* 错误报告仅包含失败行

---

# 八、与现有接口/表的关系说明

## 数据写入目标

* 备注字段最终落库于：
  **`tracking_outbound_order_detail.note`**

## 记录定位方式

* 通过导入行中的 **跟踪号 + 店铺**
* 映射到对应的 `tracking_outbound_order.id`
* 再定位对应的 `tracking_outbound_order_detail` 记录

---

# 九、非功能性要求（验收口径）

* 不允许静默失败
* 每一条失败必须有**明确、可复现的错误原因**
* 支持导入成功但存在失败行的混合结果
* 不影响现有：

  * 分页查询
  * 导出
  * 单条备注查询 / 更新接口

---

# 十、验收判定标准（给测试用）

* 文件校验、数据校验、覆盖规则、错误报告行为与上述描述完全一致
* 错误文案与枚举保持一致，不允许模糊描述
* 导入后通过分页列表/单条查询接口可正确看到备注变化

---



















2) 模板下载/导入链路参考（tms-base-biz 已有实践）
获取 STS：FileController.getSTSToken（/file/oss/getSTSToken），前端拿临时凭证直传 OSS。
创建导入任务：示例 BaseBestqiSupplierController.createEcSupplierImportTask：前端上传到 OSS 后，携带 ossFilePath、originFileName 调此接口，服务端用 commonTaskInfoService.createTask 入库，返回 taskId。
MQ 触发 & 异步处理：任务中心推送到 MQ，消费者调用 Handler：
典型 Handler：ImportEcSupplierHandler / ImportShippingMethodCarrierHandler（路径：org/bsq/tms/base/integration/mq/handler）
流程：从 OSS 读 Excel → 校验/分组/去重 → 业务处理（写库/绑定）→ 生成错误文件（如有）→ 更新任务状态。
任务查询：/task/query（task center）可查进度/结果；错误文件通常上传 OSS，链接写回任务结果。
模板下载：项目未见现成“下载模板”接口；通用做法：
模板文件放 OSS 或 classpath，提供 GET /tracking/outbound-orders/import/template，流式返回；或直接暴露模板的 OSS URL。
前端“下载模板”按钮直接访问上述接口/URL。
3) 备注导入落地建议（结合需求文档 35-50）
字段：跟踪号、店铺、备注；唯一定位：跟踪号+店铺。
接口链路（仿上）：
1) 前端：获取 STS → 上传 Excel 至 OSS → 调用“创建导入任务”接口（需新增 Controller），传 ossFilePath、originFileName。
2) 服务端：创建任务（TaskCreateVO 指向新导入枚举/路由），返回 taskId。
3) MQ：消费者调用“备注导入 Handler”。
4) Handler：从 OSS 读模板 → 校验（跟踪号存在且匹配店铺、文件内去重、允许覆盖备注）→ 定位 tracking_outbound_order_detail by tracking_number + shop → 更新 note（覆盖写）→ 生成错误报告 Excel（部分成功），上传 OSS，写回任务结果。
可直接参考 ImportEcSupplierHandler 的结构（读取 OSS → 校验 → 按业务主键分组 → 成功/错误分流 → 生成错误文件 → 更新任务状态）。



















1）分页展示是否受影响  
- 目前分页和导出共用 `TrackingOutboundOrderEnrichmentService.enrichAbnormalLabels`。如果直接在这里做“最严重/最新”挑选，分页列表也会变成精简后的标签。  
- 规避方式：  
  - 方案 A：在 enrichment 中新增布尔参数（或拆分方法），分页走“原样展示”（不裁剪），导出走“裁剪最严重/最新”。  
  - 方案 B：分页继续用 enrichAbnormalLabels，导出另加一个私有方法（或在 Handler 中二次处理）对标签做裁剪后再写 Excel。  
- 推荐：保持分页原样，导出单独裁剪，避免改动列表的用户体验。

2）模板下载与表格导入参考  
- 项目内未找到现成的“模板下载”代码片段；可复用通用思路：  
  - 将 Excel 模板放入 `resources/templates/`（或 OSS），提供 Controller `GET /tracking/outbound-orders/import/template`，用 `ResponseEntity<byte[]>` 流式返回。  
  - 解析导入文件可参考已有导入链路的异步模式：任务中心 + MQ + Handler；参考文件：`storage/service/impl/StorageBillImportRecordAppServiceImpl`（创建任务、发送 MQ），以及同模块的 Processor/Handler 结构。  
  - Excel 处理可继续使用已有的 `ExcelHandler`（当前用于导出），或仿照导入模块的读写方式。

备注导入（需求要点）落地建议（基于模板字段 跟踪号+店铺+备注）：  
- Controller：上传文件 → 创建导入任务 → MQ 投递（与导出类似的异步模式）。  
- Handler/Processor：  
  - 读取 Excel → 校验（跟踪号存在且匹配店铺、文件内去重、允许覆盖备注）  
  - 按 `tracking_number + shop` 定位唯一单据，写 `tracking_outbound_order_detail.note`（已有实体字段）。  
  - 支持部分成功，生成错误报告（用 ExcelHandler 生成失败行表），OSS 链接回写任务结果。  
- 模板下载：静态模板放资源或 OSS，提供下载接口，前端“下载模板”按钮直接访问。

导出“最严重/最新”裁剪方案（用于导出端，不影响分页展示）：  
- 在导出 Handler 查询完详情后，对 `abnormalLabels` 进行二次处理：  
  - 按 `trackingOutboundOrderId` + `level1` 分组；  
  - 同一 `level1` 下按权重（如上网超时：7天>48h>24h；物流停滞：14天>7天>5天）优先，其次按 `triggerTime` 倒序，取最严重/最新一条；  
  - 汇总所有 `level1` 的最重标签，生成新的 `abnormalLabels` 和 `abnormalLabelText`（优先二级名称，有二级则用二级，否则用一级）。  
- 权重表可在导出处理处维护 Map，未来可配置化。





























---

## 一、功能名称

**尾程轨迹 – 导入备注（批量）**

---

## 二、功能目标

支持用户通过 Excel 模板**批量为尾程轨迹单据导入备注信息**，在保证数据准确性的前提下，支持**部分成功导入**，并对失败数据给出**明确、可定位的错误原因反馈**。

---

## 三、入口与触发方式

* 页面入口：**尾程轨迹列表页**
* 操作按钮：**「导入备注」**
* 操作方式：弹窗形式进行 Excel 文件上传

---

## 四、Excel 模板规范

### 4.1 模板获取

* 用户可通过【下载模板】按钮获取标准模板
* 模板字段不可修改字段名与顺序

### 4.2 模板字段定义

| 字段名 | 是否必填 | 说明                 |
| --- | ---- | ------------------ |
| 跟踪号 | 是    | 尾程物流跟踪号，用于定位单据     |
| 店铺  | 是    | 店铺名称（与系统中店铺名称完全一致） |
| 备注  | 否    | 用户自定义备注内容          |

> **联合唯一定位规则**：
> 系统通过 **「跟踪号 + 店铺」** 联合定位唯一尾程轨迹单据。

---

## 五、导入处理流程

### 5.1 用户操作流程

1. 用户点击【导入备注】
2. 下载模板并填写数据
3. 上传 Excel 文件
4. 点击【保存】
5. 系统进入**异步导入处理**
6. 页面提示：

   > “数据导入中，大概需要 1～5 分钟，请稍后在【消息中心】查看处理结果”

---

## 六、导入处理规则（核心）

### 6.1 数据处理模式

* **支持部分导入成功**
* 单行数据失败 **不影响其他行导入**
* 所有行均会被校验并生成处理结果

---

### 6.2 校验规则与错误定义

#### 校验规则一：跟踪号合法性

* 校验内容：

  * 跟踪号是否存在
  * 是否能在系统中定位到尾程轨迹单据
* 校验失败结果：

  * 本行导入失败
* 错误原因提示：

  > 跟踪号不正确

---

#### 校验规则二：店铺合法性

* 校验内容：

  * 店铺是否存在
  * 是否与该跟踪号所属单据匹配
* 校验失败结果：

  * 本行导入失败
* 错误原因提示：

  > 店铺名称不正确

---

#### 校验规则三：文件内重复校验

* 校验内容：

  * 同一个 Excel 文件中
    **跟踪号 + 店铺** 是否重复出现
* 校验失败结果：

  * 本行导入失败
* 错误原因提示：

  > 与当前文件数据重复

---

#### 校验规则四：与系统已有备注的冲突处理

* 校验内容：

  * 系统中已存在相同 **跟踪号 + 店铺** 的备注
* 处理策略：

  * **允许覆盖**
* 处理结果：

  * 使用 Excel 中的备注内容覆盖系统原有备注
* 错误提示：

  * 无（视为正常导入）

---

## 七、导入结果反馈机制

### 7.1 成功导入

* 符合所有校验规则的行：

  * 成功写入数据库
  * 更新对应尾程轨迹单据的备注字段

---

### 7.2 导入失败反馈

* 系统生成【错误报告表】
* 错误报告字段如下：

| 字段名  | 说明          |
| ---- | ----------- |
| 跟踪号  | 原始导入值       |
| 店铺   | 原始导入值       |
| 备注   | 原始导入值       |
| 错误原因 | 明确失败原因（见下表） |

---

### 7.3 错误原因枚举说明

| 错误原因      | 说明             |
| --------- | -------------- |
| 跟踪号不正确    | 无法通过跟踪号定位系统单据  |
| 店铺名称不正确   | 店铺不存在或与跟踪号不匹配  |
| 与当前文件数据重复 | Excel 内部出现重复数据 |
| （无）       | 表示导入成功或覆盖成功    |

---

## 八、异步与结果查看

* 导入过程为**异步执行**
* 用户可：

  * 留在当前页面
  * 或跳转【消息中心】查看任务状态
* 导入完成后：

  * 成功 / 失败状态更新
  * 若存在失败数据，可下载错误报告 Excel

---

## 九、设计要点总结（给研发 & 测试看的）

* 导入以 **「跟踪号 + 店铺」作为唯一业务主键**
* 支持**覆盖写入**
* 支持**部分成功**
* 所有失败必须**逐行给出明确错误原因**
* 不允许 silent fail（静默失败）




















# 260213

## 列表查询修改

### 需求 1：全链路增加备注（tracking_outbound_order_detail.note）

#### A. DB

你已经加了 `note VARCHAR(500) NULL`（上一轮 SQL 里我们给过）——这里不赘述。

#### B. 代码改动点（必须改）

1. **VO 增加字段**
    
2. **Mapper resultMap 增加映射**
            
3. **listDetailsByIds select 增加字段**
    
    - `SELECT d.note, ...`
        
4. **导出也要带备注**
    
    - 如果导出用同一套 `listDetailsByIds`，那自动带上；否则导出 select 也加 `note`
        
5. **归档状态筛选**
    
    - 两个接口（分页查询和导出）只查询未归档数据，需要在所有涉及 `tracking_outbound_order_detail` 的查询条件中加上 `d.archive_status = 0`
        

> 备注不影响查询条件，只要“能查出来并返回/导出”就算全链路完成。

---

### 需求 2：异常标签筛选逻辑改造（exceptionLevel2List → abnormal_label → tracking_outbound_order_id → 返回 name）

你要的核心变化是两件事：

1. **查询条件的关联键**从 `outbound_order_code` 改为 `tracking_outbound_order_id`
    
2. **响应中的标签内容**从 code 改为 **name**（字典映射）

---

#### 2.1 查询条件改造（whereCondition）

##### 现状（你现在的 SQL）

```xml
AND EXISTS (
  SELECT 1 FROM tracking_abnormal_label l
  WHERE l.outbound_order_code = o.output_order_code
  AND l.exception_flag_level2 IN (...)
)
```

##### 改造后（符合你新口径）

```xml
AND EXISTS (
  SELECT 1 FROM tracking_abnormal_label l
  WHERE l.tracking_outbound_order_id = o.id
  AND l.is_deleted = 0
  AND l.exception_flag_level2 IN (...)
)
```

落点文件：`TrackingOutboundOrderMapper.xml` 的 `<sql id="whereCondition">`

> 你说“前端只会传所有被选中的子标签 code（exceptionLevel2List）”，所以**一级 exceptionLevel1List 的条件可以保留兼容**，但前端不传时不会触发；真正主逻辑以二级为准。

---

#### 2.2 异常标签填充改造（EnrichmentService + AbnormalLabelMapper）

你现在 enrichment 是按 `outputOrderCodes` 查标签。新表加了 `tracking_outbound_order_id` 后，最合理的批量方式是：

##### A. 改 mapper：按主表 id 批量查

文件：`TrackingAbnormalLabelMapper.xml`

新增一个 select（示意）：

- 入参：`List<Long> trackingOutboundOrderIds`
    
- select 字段至少包含：`tracking_outbound_order_id, exception_flag_level1, exception_flag_level2`
    

并且 VO/ResultMap 也要能接 `trackingOutboundOrderId`。

> 同时保留原来的 `listByOrderCodes` 也行（兼容老逻辑/排查），但 enrichment 改用新方法。

##### B. 改 enrichment：按主表 id 分组回填

文件：`TrackingOutboundOrderEnrichmentService.java`

现状是（改造之后这个listByOrderCodes删掉）：

- 收集 `outputOrderCode`
    
- `mapper.listByOrderCodes`
    
- 按 `outboundOrderCode` 分组回填
    

改造后：

- 收集 `vo.getId()`（或 `getTrackingOutboundOrderId()`，你 VO 里两者目前一样）
    
- `mapper.listByOrderIds`
    
- 按 `trackingOutboundOrderId` 分组回填
    

---

#### 2.3 code → name 字典映射（异常标签）

你明确要求用 `DictHandler`，并且要用 code→name 的方法：  
`queryDictCodeToItemValueToTextByCodeList()`（code → 中文名称）

##### 实现策略（推荐：一次批量映射，避免 N+1）

在 `TrackingOutboundOrderEnrichmentService.enrichAbnormalLabels()` 里：

1. 把本次分页 records 里的所有异常标签 code 收集出来（去重）：
    
    - level1Codes
        
    - level2Codes
        
2. 调 `dictHandler.queryDictCodeToItemValueToTextByCodeList(dictCode, codeList)`
    
    - 这里的 `dictCode` 需要你们字典定义（例如：`tracking_exception_level1` / `tracking_exception_level2`，具体以 sys_dict 配置为准）
        
3. 得到 map：`code -> name`
    
4. 回填到 VO：
    
    - 新增 `level1Name/level2Name` 字段更安全，注意导出用的是`level1Name/level2Name`，原变量正常存code

> 提到的 `RuleParser.convertChineseToCode()` 是“中文→code”场景；你这次是“code→name”，用另一个方法就行。

---

### 需求 3：出库单类型 outbound_order_type（code → name）

#### 现状

`TrackingOutboundOrderMapper.xml` 直接返回 `o.outbound_order_type` 到 `outboundOrderType`（code）。

#### 改造方案（推荐：在 enrichment 做字典映射）

1. `listDetailsByIds` 仍然 select 出 `o.outbound_order_type`（code 保留）
    
2. enrichment 批量收集 outboundOrderTypeCodes
    
3. 调 `dictHandler.queryDictCodeToItemValueToTextByCodeList(outboundOrderTypeDictCode, codes)`
    
4. 回填到 VO：
    
    -  VO新增一个 `outboundOrderTypeName`，原来的变量保留，正常传code


落点文件：

- `TrackingOutboundOrderResponceVO`（加 `outboundOrderTypeCode/outboundOrderTypeName` 或覆盖）
    
- `TrackingOutboundOrderEnrichmentService.java`（新增字典映射逻辑）
    

---

### 三、你这次改造后，SQL/性能上要注意的点（非常关键）

你新逻辑会让异常标签筛选依赖 `tracking_abnormal_label.tracking_outbound_order_id`，这就要求：

- `tracking_abnormal_label` 必须有索引：`idx_tracking_outbound_order_id(tracking_outbound_order_id)`（你前面已要求“补一个索引”，这个就是最值的那个）
    
- 如果异常筛选经常还要带 `exception_flag_level2`，可以再加联合索引：
    
    - `idx_toid_level2(tracking_outbound_order_id, exception_flag_level2)`

这样 `EXISTS` 子查询会非常稳。

---

### 四、“改造清单”（按文件/步骤）

#### 1）表结构已改（你已做）

- tracking_outbound_order_detail：`note`、`archive_status`
    
- tracking_abnormal_label：`tracking_outbound_order_id` + index（你前面刚加）
    

#### 2）改查询 SQL

- `TrackingOutboundOrderMapper.xml`
    
    - whereCondition：所有涉及 `tracking_outbound_order_detail` 的 EXISTS 子查询都加上 `d.archive_status = 0`
        
    - whereCondition：exceptionLevel2List 的 EXISTS 关联键改为 `l.tracking_outbound_order_id = o.id`
        
    - listDetailsByIds：LEFT JOIN 条件中加上 `d.archive_status = 0`
        
    - listDetailsByIds：select 增加 `d.note`
        

#### 3）改异常标签 mapper

- `TrackingAbnormalLabelMapper.xml`
    
    - 新增 `listByOrderIds(List<Long> ids)`，记得增加完把旧的删掉
        
    - resultMap/VO 增加 `trackingOutboundOrderId`
        

#### 4）改 enrichment

- `TrackingOutboundOrderEnrichmentService.java`
    
    - 异常标签批量查询改为按 `orderId`
        
    - 引入 `DictHandler`，批量做：
        
        - exception level1/level2 code→name
            
        - outbound_order_type code→name
            
    - note 不用 enrichment，只要 mapper 查出来映射到 VO 就行
        

#### 5）改 VO
	要注意两个code转name的地方要与导出同步，导出和查询都只要code不要name

- `TrackingOutboundOrderResponceVO`
    
    - 增加 `note`
        
    - VO新增一个 `outboundOrderTypeName`，原来的变量保留，正常传code，异常标签同理
        

---



1. 数据字典（sys_dict、sys_dict_item）的参考实现
工具类： DictHandler
位置：org.jeecg.bestqi.dict.DictHandler
主要方法：
queryDictCodeToItemTextToValueByCodeList() - 中文名称 → code 的映射
queryDictCodeToItemValueToTextByCodeList() - code → 中文名称的映射
addDictItem() - 添加字典项
转换方法： convertChineseToCode()
位置：RuleParser.java (第432行)
功能：将中文值转换为字典 code
实现方式：通过 dictHandler.queryDictCodeToItemTextToValueByCodeList() 获取映射关系
2. 分类字典（sys_category）的现有实现
工具类： SystemCategoryUtils
位置：org.bsq.tms.fee.modules.tracking.utils.SystemCategoryUtils
现有方法：
findExceptionTagSystemAndChildren() - 根据 code 查找根节点及其所有子节点
findChildrenRecursively() - 递归查找子节点
API 接口： ISysBaseAPI
位置：org.jeecg.common.system.api.ISysBaseAPI
相关方法（已注释，但可参考）：
queryAllSysCategory() - 查询所有分类字典（当前代码库中已使用）
loadCategoryDictItemByNames() - 反向翻译分类字典，根据名称获取ID（用于导入）





































# 260212

下面给你一套**“只到 Controller + DTO + VO”**的落地方案（不写具体实现代码/SQL），你直接丢给 Cursor 让它按你们项目代码风格补齐即可。

> 约束已遵守：
>
> * 全部用 **tracking**（不出现 trajectory）
> * **接口路径不包含 /api**
> * 只做：**列表查询、列表导出**
> * “系统订单号”= `business_order_code`（海外仓/易仓单号）
> * “查询轨迹”= `tracking_outbound_order_detail.api_type`
> * 状态展示规则：`COALESCE(sub, parent)`

---

## 1）接口设计（Controller 层）

### 1.1 路径与职责

建议 Controller：`TrackingOutboundOrderController`

* **列表查询（分页）**

  * `POST /tracking/outbound-orders/page`
  * 入参：`TrackingOutboundOrderPageRequestDTO`
  * 出参：`PageResult<TrackingOutboundOrderListVO>`（或你们现有分页包装）

* **列表导出（异步任务）**

  * `POST /tracking/outbound-orders/export`
  * 入参：`TrackingOutboundOrderExportQueryDTO`（一般与 page query 相同，但可带导出字段/格式）
  * 出参：异步导出：返回 `ExportTaskVO{taskId}`，后台生成文件后用户下载（更稳）

---

## 2）DTO 设计

### 2.1 通用批量搜索字段（最多200条）

你们前端有“单个/批量搜索，每次最多200条”的输入框，建议统一设计为：

* `List<String> ...List`（批量）
* 或 `String ...Text`（前端传一段文本，后端 split 去空格换行逗号）

为了兼容性更好，DTO 可以两者都带：**list 优先，其次 text 解析**（实现逻辑放 Service）。

### 2.2 列表查询 DTO（分页）

`TrackingOutboundOrderPageRequestDTO`

* 分页

  * `Integer pageNo`
  * `Integer pageSize`

* 组件一：精准/批量（最多200）

  * `String trackingNumberText`
  * `List<String> trackingNumbers`
  * `String outputOrderCodeText`
  * `List<String> outputOrderCodes`
  * `String platformOrderCodeText`
  * `List<String> platformOrderCodes`
  * `String businessOrderCodeText`  // 系统订单号（海外仓/易仓单号）
  * `List<String> businessOrderCodes`

* 组件二：仓库（模糊）

  * `String warehouseKeyword`  // 对应 warehouse_code like

* 组件三：时间范围（yyyy-MM-dd 或 datetime，按你们前端传参）

  * `LocalDateTime paidTimeStart`
  * `LocalDateTime paidTimeEnd`
  * `LocalDate orderAssignDateStart`   // detail.date
  * `LocalDate orderAssignDateEnd`
  * `LocalDateTime verifyDateStart`
  * `LocalDateTime verifyDateEnd`
  * `LocalDateTime outboundTimeStart`
  * `LocalDateTime outboundTimeEnd`
  * `LocalDateTime onlineTimeStart`
  * `LocalDateTime onlineTimeEnd`
  * `LocalDateTime signTimeStart`
  * `LocalDateTime signTimeEnd`

* 组件四：承运商（模糊）

  * `String carrierKeyword`

* 组件五：异常标签

  * `List<String> exceptionLevel1List` // 一级多选
  * `List<String> exceptionLevel2List` // 二级（可选；是否需要由前端传）

* 组件六：渠道

  * `List<String> channelCodes`

* 组件七：物流方式

  * `List<String> shippingMethodCodes`
  * `List<String> shippingMethodNames` // 如果前端只给 name

* 组件八：店铺

  * `List<String> shopCodes`

* 组件九：VC 类型（单选）

  * `String vcType` // PREPAID/COLLECT/DF

* 组件十：出库类型（多选）

  * `List<String> outboundOrderTypes`

* 组件十一：查询轨迹（单选）

  * `Integer queriedFlag`

    * 0=未查询（d.api_type=0）
    * 1=已查询（d.api_type!=0）

* 列表隐含筛选/扩展（可选）

  * `String logisticsStatus` / `List<String> logisticsStatusList`（如果页面后面要加“轨迹状态筛选”）
  * `String abnormalStatus` / `List<String> abnormalStatusList`

* 排序（先固定也行）

  * `String orderBy`（默认 paid_time desc）
  * `Boolean orderDesc`

> 你们现在口径是“按付款时间降序”，DTO 不暴露也可以，直接在 Service 固定。

---

### 2.3 导出 DTO

`TrackingOutboundOrderExportDTO`

* 绝大多数字段与 `TrackingOutboundOrderPageQueryDTO` 一样（建议复用/继承）
* 额外：

  * `String exportFormat`：`CSV` / `XLSX`（可选）
  * `List<String> exportColumns`：如果未来要支持选择导出列（可不做）
  * `Integer maxExportSize`：保护阈值（可不做）

---

## 3）VO 设计（返回给前端）

### 3.1 列表行 VO

`TrackingOutboundOrderResponseVO`

* 主键（前端展示不一定要，但用于跳详情/操作）

  * `Long id`
  * `Long trackingOutboundOrderId`（如果你想返回主表id即可）

* 表头字段（按你之前定的列表表头）

  * `String trackingNumber`
  * `String outputOrderCode`
  * `String warehouseCode`
  * `String platformOrderCode`
  * `String businessOrderCode`  // 系统订单号（海外仓/易仓单号）
  * `String shopCode`
  * `String shopName` // 你映射里提到 base_channel_shop，可在 service 补
  * `String channelCode`
  * `String carrierName`
  * `String shippingMethodCode`
  * `String shippingMethodName`
  * `LocalDateTime paidTime`
  * `LocalDate orderAssignDate`
  * `LocalDateTime verifyDate`
  * `LocalDateTime outboundTime`
  * `LocalDateTime onlineTime`
  * `LocalDateTime signTime`
  * `BigDecimal signDuration`
  * `LocalDateTime trackingLastUpdateTime`
  * `String outboundOrderType`
  * `String vcType`
  * `String postalCode`

* 状态展示字段（按你确认的 COALESCE 规则）

  * `String logisticsStatus`     // 展示值：COALESCE(sub,parent)
  * `String abnormalStatus`      // 展示值：COALESCE(sub,parent)

* 查询轨迹

  * `Integer apiType`            // 0未查询/1 17track/2 fedex
  * `Boolean queried`            // apiType != 0

* 异常标签（列表展示建议直接给结构化，前端好渲染）

  * `List<TrackingAbnormalLabelVO> abnormalLabels`

    * `String level1`
    * `String level2`

> 如果你们列表只展示“异常标签字符串”，也可以给：

* `String abnormalLabelText`（比如 level1-level2 拼接，用 “; ”分隔）

---

### 3.2 分页返回 VO（如果你们没有统一分页包装）

`TrackingOutboundOrderPageVO`

* `Long total`
* `List<TrackingOutboundOrderListVO> records`

---

### 3.3 导出 VO（如果采用异步导出）

`ExportTaskVO`

* `String taskId`
* `String status`
* `String downloadUrl`（如果你们有文件中心/OSS）

---

## 4）Controller 方法签名建议（只到定义级别，不写实现）

### TrackingOutboundOrderController

* `page(TrackingOutboundOrderPageQueryDTO dto) -> PageResult<TrackingOutboundOrderListVO>`
* `export(TrackingOutboundOrderExportQueryDTO dto, HttpServletResponse response) -> void`

  * 或 `export(TrackingOutboundOrderExportQueryDTO dto) -> ExportTaskVO`

---

## 5）导出字段与列表字段一致（避免“导出一套、列表一套”）

导出 VO 可以直接复用 `TrackingOutboundOrderListVO`，唯一差异是：

* 导出不需要 `id`、`trackingOutboundOrderId`
* 导出如果要“异常标签文本”，建议 VO 里同时保留结构化 + 文本，导出用文本列。

---

## 6）命名与包路径建议（遵循你们工程结构，不强行规定）

按你们之前 trajectory 模块的结构类比，tracking 模块可参考：

* `modules/tracking/controller/TrackingOutboundOrderController`
* `modules/tracking/dto/TrackingOutboundOrderPageRequestDTO`
* `modules/tracking/dto/TrackingOutboundOrderExportQueryDTO`
* `modules/tracking/vo/TrackingOutboundOrderResponseVO`
* `modules/tracking/vo/TrackingAbnormalLabelVO`
---


着重注意点
    1. 参数校验替代手工校验
      - 原：BaseWarehouseServiceImpl.saveWarehouseTime 手写判空、正则校验、枚举值判断（约 232-243 行）。
      - 后：在 BaseWarehouseTimeSaveParam 上用注解完成：
        - @NotNull(baseWarehouseId)
        - @Pattern("^([01]\\d|2[0-3]):[0-5]\\d$")(cutoffTime)
        - @Min(0) @Max(3)(overtimeMask)
        Controller 加 @Validated，Service 删除对应手工校验段。
          
    2. 删除手工获取用户ID
      - 原：BaseWarehouseServiceImpl 245-257 行尝试 UserContext.getCurrentFeiShuUserId()，失败用 system。
      - 后：直接删除；依赖拦截器/切面自动填充 createdBy/updatedBy（参考 .1log.md 中 MybatisInterceptor）。

    3. 精简 Controller 逻辑
      - 原：BaseWarehouseController 新增的 /time/detail、/time/save 各有日志与冗余变量。
      - 后：简化为直接调用 Service 并返回 Result.OK(...)，参数名同步 baseWarehouseId，/time/save 使用 @Validated。
    





















# 260210
## 一、需求背景

1、 prd链接地址：[倍思奇供应链尾程项目PRD](https://bestqi-cxkj.feishu.cn/docx/Pds3dnm84odV1Axhrc7cdqeVn3e)

> 2、其他文档：[海外仓账单费用项](https://bestqi-cxkj.feishu.cn/sheets/JwiosOg8ihUHTzt1gOTcz67InMb?sheet=SUZ97a)，[供应链尾程项目计划](https://bestqi-cxkj.feishu.cn/wiki/KaDuwb9Lsi0p9Jkmr2BcbQudndh?sheet=Emepc4&table=tblKPrXXgIEH8GF0&view=vewsSzKUiZ)

> 3、字段说明：

> 4、性能指标：

## 二、挑战和目标

  

### 2.1 业务挑战

  

- 多源异构：出入库、仓租、补录三套流程已分别成型，但口径不一致，需要在统一的计提分摊明细中做到字段齐备且语义一致（参见《8.5.4.2 费用计提分摊明细字段解析》）。
    
- 多种触发：日常批量、周频批量（部分服务商）、补录手动触发需要统一调度，还要保证同一类型、同一范围不会被重复执行。
    
- 准确率与质量：价卡/测算接口虽已提供，但必须保证参数完整、调用幂等，并对异常（数据不完整、价卡缺失等）快速定位与回流。
    
      
    

### 2.2 技术目标

构建一个完整的尾程轨迹管理系统，实现从OMS系统同步出库单数据，通过Fedex/17Track接口获取物流轨迹，结合自定义预警规则监控异常状态，并提供完整的轨迹查询、分析和归档功能。

  

## 三、技术方案

### 1 核心功能

- OMS出库单数据同步与过滤
    
- 第三方物流轨迹查询（Fedex/17Track）
    
- 自定义异常状态监控与预警
    
- 轨迹数据统计与分析（出库率、上网率、妥投率）
    
- 手动操作功能（更新轨迹、归档、备注管理）
    
      
    

### 2. 系统架构设计

  

#### 2.1 技术栈

- **后端框架**: Spring Boot 3.4.5
    
- **数据库**: MySQL 8.0+
    
- **缓存**: Redis
    
- **消息队列**: RabbitMQ/Kafka（用于异步任务）
    
- **任务调度**: Quartz/XXL-Job
    
- **API****文档**: Swagger/OpenAPI
    
      
    

#### 2.2 架构分层

```Plain
├── 接口层 (Controller)
├── 业务层 (Service)
├── 数据访问层 (Repository)
├── 外部接口适配层 (Adapter)
├── 定时任务层 (Job)
├── 工具层 (Utils)
└── 实体层 (Entity)
```

  

### 3. 数据库设计

#### 3.1 核心表结构

##### 3.1.1 出库单主表 (tracking_outbound_order)

```SQL
CREATE TABLE tracking_outbound_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    output_order_code VARCHAR(50) NOT NULL COMMENT '出库单号',
    tracking_number VARCHAR(100) NOT NULL COMMENT '跟踪号',
    warehouse_code VARCHAR(50) COMMENT '仓库编码',
    platform_order_code VARCHAR(100) COMMENT '平台订单号(参考号)',
    business_order_code VARCHAR(100) COMMENT '海外仓单号/易仓单号',
    shop_code VARCHAR(50) COMMENT '店铺编码',
    channel_code VARCHAR(50) COMMENT '平台渠道(AMZ-sc, VC等)',
    carrier_name VARCHAR(100) COMMENT '承运商名称',
    shipping_method_code VARCHAR(100) COMMENT '运输方式编码',
    shipping_method_name VARCHAR(100) COMMENT '运输方式名称',
    is_multi_channel_order tinyint COMMENT '是否多渠道单 0否 1是',
    
    -- 时间字段
    order_time DATATIME COMMENT '下单时间',
    paid_time DATETIME COMMENT '付款时间',
    verify_date DATETIME COMMENT '审核完成时间',
    outbound_time DATETIME COMMENT '出库时间',
    sign_time DATETIME COMMENT '签收时间',
    tracking_last_update_time DATETIME COMMENT '物流轨迹最后更新时间',
    outbound_status tinyint default 0 not null comment '出库单状态 0 未发货 1 已出库 2已作废',
    archive_status TINYINT DEFAULT 0 COMMENT '归档状态 0-未归档 1-已归档',
    
    -- 附加信息
    outbound_order_type VARCHAR(50) COMMENT '出库单类型',
    vc_type VARCHAR(20) COMMENT 'VC类型(PREPAID,COLLECT,DF)',
    postal_code VARCHAR(255) COMMENT '邮编',
    source_platform VARCHAR(20) DEFAULT '0' COMMENT '数据来源 2:来自易仓,其余：来自oms',
    source_id BIGINT COMMENT '源数据ID',
    
    -- 系统字段
    created_by            varchar(128)                         null comment '创建人',
    created_time          timestamp  default CURRENT_TIMESTAMP not null comment '创建时间',
    updated_by            varchar(128)                         null comment '更新人',
    updated_time          timestamp  default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_deleted            tinyint(1) default 0                 not null comment '逻辑删除 0/1'
    version INT DEFAULT 0 COMMENT '版本号',
    INDEX idx_tracking_no(tracking_no),
    INDEX idx_output_order_code(output_order_code),
    INDEX idx_platform_order_code(platform_order_code),
    INDEX idx_business_order_code(business_order_code),
    INDEX idx_order_assign_date(order_assign_date),
    INDEX idx_logistics_status(logistics_status),
    INDEX idx_archive_status(archive_status),
    INDEX idx_outbound_time(outbound_time),
    UNIQUE KEY uk_tracking_outbound_order(tracking_outbound_order,shop_code)
) COMMENT='出库单主表';
```

##### 3.1.2 出库单状态子表 (tracking_logistics_track_detail)

```SQL
CREATE TABLE tracking_outbound_order_detail (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tracking_outbound_order_id BIGINT NOT NULL COMMENT '出库单主表ID',
    output_order_code VARCHAR(50) NOT NULL COMMENT '出库单号',
    tracking_number VARCHAR(100) NOT NULL COMMENT '跟踪号',
    -- 时间字段
    order_time DATATIME COMMENT '下单时间',
    paid_time DATETIME COMMENT '付款时间',
    verify_date DATETIME COMMENT '审核完成时间',
    order_assign_date DATE COMMENT '订单归属日期',
    outbound_time DATETIME COMMENT '出库时间',
    outbound_duration DECIMAL(10,1) COMMENT '出库时长(H)',
    online_time DATETIME COMMENT '上网时间',
    online_duration DECIMAL(10,1) COMMENT '上网时长(H)',
    sign_time DATETIME COMMENT '签收时间',
    sign_duration DECIMAL(10,1) COMMENT '签收时长(H)',
    tracking_last_update_time DATETIME COMMENT '物流轨迹最后更新时间',
    -- 状态字段
    logistics_status VARCHAR(50) COMMENT '物流状态',
    logistics_sub_status VARCHAR(50) COMMENT '物流子状态',
    abnormal_status VARCHAR(50) COMMENT '异常状态',
    abnormal_sub_status VARCHAR(50) COMMENT '异常子状态',
    -- 系统字段
    created_by            varchar(128)                         null comment '创建人',
    created_time          timestamp  default CURRENT_TIMESTAMP not null comment '创建时间',
    updated_by            varchar(128)                         null comment '更新人',
    updated_time          timestamp  default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_deleted            tinyint(1) default 0                 not null comment '逻辑删除 0/1'
    INDEX idx_tracking_outbound_order_id(tracking_outbound_order_id)
) COMMENT='出库单主表';
```

  

##### 3.1.3 物流轨迹明细表 (tracking_logistics_track_detail)

```SQL
CREATE TABLE tracking_logistics_track_detail (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    outbound_order_code VARCHAR(50) NOT NULL COMMENT '出库单编码',
    tracking_number VARCHAR(100) NOT NULL COMMENT '跟踪号',
    tracking_time_iso varchar(50) NOT NULL COMMENT '轨迹时间ISO',
    tracking_time_utc varchar(50) NOT NULL COMMENT '轨迹时间UTC',
    tracking_time DATETIME NOT NULL COMMENT '轨迹时间',
    tracking_description VARCHAR(500) COMMENT '轨迹描述',
    tracking_location VARCHAR(200) COMMENT '轨迹地点',
    tracking_status_level1 VARCHAR(50) COMMENT '轨迹状态',
    tracking_status_level2 VARCHAR(50) COMMENT '轨迹子状态',
    api_type VARCHAR(20) COMMENT '数据来源(Fedex/17Track)',
    raw_data JSON COMMENT '原始接口返回数据',
    sort_order INT DEFAULT 0 COMMENT '排序序号',
    created_by            varchar(128)                         null comment '创建人',
    created_time          timestamp  default CURRENT_TIMESTAMP not null comment '创建时间',
    updated_by            varchar(128)                         null comment '更新人',
    updated_time          timestamp  default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_deleted            tinyint(1) default 0                 not null comment '逻辑删除 0/1' 
    INDEX idx_outbound_order_code(outbound_order_code),
    INDEX idx_tracking_no(tracking_no),
    INDEX idx_track_time(track_time)
) COMMENT='物流轨迹明细表';
```

  

##### 3.1.4 异常标签表 (tracking_abnormal_label)

```SQL
CREATE TABLE tracking_abnormal_label (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    outbound_order_code VARCHAR(50) NOT NULL COMMENT '出库单编码',
    exception_flag_level1 VARCHAR(50) NOT NULL COMMENT '一级标签',
    exception_flag_level2 VARCHAR(50) COMMENT '二级标签',
    trigger_time DATETIME NOT NULL COMMENT '触发时间',
    created_by            varchar(128)                         null comment '创建人',
    created_time          timestamp  default CURRENT_TIMESTAMP not null comment '创建时间',
    updated_by            varchar(128)                         null comment '更新人',
    updated_time          timestamp  default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_deleted            tinyint(1) default 0                 not null comment '逻辑删除 0/1'
    INDEX idx_outbound_order_code(outbound_order_code),
    INDEX idx_label_type(label_type),
    INDEX idx_current_status(current_status),
    UNIQUE KEY uk_order_label(outbound_order_code, label_type, label_sub_type)
) COMMENT='异常标签表';
```

  

##### 3.1.5 轨迹查询任务表 (tracking_query_task)

```SQL
CREATE TABLE tracking_query_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    outbound_order_id BIGINT NOT NULL COMMENT '出库单ID',
    tracking_no VARCHAR(100) NOT NULL COMMENT '跟踪号',
    carrier_code VARCHAR(50) COMMENT '承运商编码',
    task_status VARCHAR(20) DEFAULT 'PENDING' COMMENT '任务状态(PENDING,PROCESSING,SUCCESS,FAILED)',
    query_source VARCHAR(20) COMMENT '查询源(Fedex/17Track)',
    query_result TEXT COMMENT '查询结果',
    error_message TEXT COMMENT '错误信息',
    retry_count INT DEFAULT 0 COMMENT '重试次数',
    
    scheduled_time DATETIME COMMENT '计划执行时间',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_tracking_no(tracking_no),
    INDEX idx_task_status(task_status),
    INDEX idx_scheduled_time(scheduled_time),
    FOREIGN KEY (outbound_order_id) REFERENCES oms_outbound_order(id)
) COMMENT='轨迹查询任务表';
```

  

##### 3.1.6 归档规则配置表 (archive_rule_config)

```SQL
CREATE TABLE archive_rule_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_name VARCHAR(100) NOT NULL COMMENT '规则名称',
    rule_type VARCHAR(50) NOT NULL COMMENT '规则类型(auto/manual)',
    condition_type VARCHAR(50) NOT NULL COMMENT '条件类型(delivery_days/status)',
    condition_value VARCHAR(200) NOT NULL COMMENT '条件值',
    is_enabled TINYINT DEFAULT 1 COMMENT '是否启用',
    description VARCHAR(500) COMMENT '规则描述',
    
    create_user VARCHAR(50) COMMENT '创建人',
    update_user VARCHAR(50) COMMENT '更新人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='归档规则配置表';
```

### 4. 核心流程设计

#### 4.1 OMS数据同步流程

暂时无法在飞书文档外展示此内容

**数据同步逻辑**：

```SQL
select a.id '出库单id',ocs.shop_code '店铺编码', output_order_code '出库单编码', order_code_num '订单号', ec_order_code '海外仓单号/易仓单号', output_status, store_name warehouse_code, a.logistic_id,
       b.logistic_no '运输方式编码', b.logistic_name '运输方式',
logistic_code '跟踪号', output_order_type, order_time '下单时间', vc_order_type , a.data_source_flag '2:来自易仓,其余：来自oms', ocs.channel_code, platform_paid_date '付款时间',
(select postal_code from oms_store_output_order_address osooa where osooa.output_order_id = a.id) postal_code
from oms.oms_store_output_order a
inner join oms.oms_channel_shop ocs on a.shop_id  = ocs.id
left join oms.oms_logistics_info b on a.logistic_id = b.logistic_id
where a.output_order_code not like 'ck%'
order by updated_time desc limit 1000;
```

  

#### 4.2 物流轨迹查询流程

暂时无法在飞书文档外展示此内容

  

**轨迹查询策略**：

```Java
public class TrackQueryStrategy {
    
    public TrackResult queryTrack(String trackingNo, String carrier) {
        // 优先使用Fedex查询
        if ("Fedex".equalsIgnoreCase(carrier)) {
            TrackResult result = fedexService.query(trackingNo);
            if (result != null && result.hasData()) {
                return result;
            }
        }
        
        // 其次使用17Track查询
        return track17Service.query(trackingNo, carrier);
    }
}
```

  

#### 4.3 异常状态检测流程

暂时无法在飞书文档外展示此内容

  

**异常规则配置示例**：

```Java
@Component
public class AbnormalRuleEngine {
    
    @Resource
    private WorkdayCalculator workdayCalculator;
    
    public List<AbnormalLabel> checkAbnormal(OmsOutboundOrder order) {
        List<AbnormalLabel> labels = new ArrayList<>();
        
        // 1. 出库超时检测
        if (order.getOutboundTime() == null) {
            long diffDays = workdayCalculator.calculateWorkdays(
                order.getOrderAssignDate(), new Date());
            if (diffDays > getConfigValue("outbound_timeout_days", 3)) {
                labels.add(createLabel("出库超时", null, order));
            }
        }
        
        // 2. 上网超时检测
        if (order.getOnlineTime() == null && order.getOutboundTime() != null) {
            long diffHours = DateUtil.betweenHour(
                order.getOutboundTime(), new Date());
            if (diffHours > getConfigValue("online_timeout_24h", 24)) {
                labels.add(createLabel("上网超时", "超24H未上网", order));
            }
            // 更多级别检测...
        }
        
        // 3. 物流停滞检测
        if (order.getOnlineTime() != null && 
            order.getDeliveryTime() == null &&
            order.getTrackLastUpdateTime() != null) {
            
            long diffDays = DateUtil.betweenDay(
                order.getTrackLastUpdateTime(), new Date());
            if (diffDays > getConfigValue("logistics_stagnation_5d", 5)) {
                labels.add(createLabel("物流停滞", "超5天未更新订单", order));
            }
        }
        
        // 4. 签收超时检测
        if (order.getPaymentTime() != null && 
            order.getDeliveryTime() == null) {
            
            long diffHours = workdayCalculator.calculateWorkHours(
                order.getPaymentTime(), new Date());
            if (diffHours > getConfigValue("delivery_timeout_96h", 96)) {
                labels.add(createLabel("签收超时", "超96H未签收", order));
            }
        }
        
        return labels;
    }
}
```

  

### 5. API接口设计

#### 5.1 控制器层设计

```Java
@RestController
@RequestMapping("/api/track")
@Api(tags = "尾程轨迹管理")
public class TrackController {
    
    @Resource
    private TrackService trackService;
    
    @GetMapping("/list")
    @ApiOperation("查询尾程轨迹列表")
    public PageResult<TrackVO> queryTrackList(TrackQueryDTO queryDTO) {
        return trackService.queryTrackList(queryDTO);
    }
    
    @PostMapping("/manual-update")
    @ApiOperation("手动更新轨迹")
    public Result<Void> manualUpdateTrack(@RequestBody List<String> orderNos) {
        trackService.manualUpdateTrack(orderNos);
        return Result.success();
    }
    
    @PostMapping("/archive")
    @ApiOperation("手动归档")
    public Result<Void> manualArchive(@RequestBody List<String> orderNos) {
        trackService.manualArchive(orderNos);
        return Result.success();
    }
    
    @PostMapping("/remark/import")
    @ApiOperation("导入备注")
    public Result<Void> importRemark(@RequestParam MultipartFile file) {
        trackService.importRemark(file);
        return Result.success();
    }
    
    @GetMapping("/statistics")
    @ApiOperation("获取统计率")
    public Result<StatisticsVO> getStatistics(TrackQueryDTO queryDTO) {
        return Result.success(trackService.calculateStatistics(queryDTO));
    }
}
```

  

#### 5.2 服务层设计

  

```Java
@Service
public class TrackServiceImpl implements TrackService {
    
    @Resource
    private OmsOutboundOrderMapper orderMapper;
    @Resource
    private TrackQueryService trackQueryService;
    @Resource
    private AbnormalDetectService abnormalDetectService;
    
    @Override
    @Transactional
    public void manualUpdateTrack(List<String> orderNos) {
        // 1. 检查任务状态
        List<OmsOutboundOrder> orders = orderMapper.selectByOrderNos(orderNos);
        List<String> processibleOrders = orders.stream()
            .filter(order -> 
                order.getDeliveryTime() == null && 
                StringUtils.isNotBlank(order.getTrackingNo()) &&
                !trackQueryService.isProcessing(order.getId()))
            .map(OmsOutboundOrder::getOutboundOrderNo)
            .collect(Collectors.toList());
        
        // 2. 创建异步任务
        if (!CollectionUtils.isEmpty(processibleOrders)) {
            trackQueryService.createManualQueryTasks(processibleOrders);
        }
    }
    
    @Override
    public StatisticsVO calculateStatistics(TrackQueryDTO queryDTO) {
        StatisticsVO statistics = new StatisticsVO();
        
        // 计算出库率
        long totalCount = orderMapper.countByCondition(queryDTO);
        long outboundCount = orderMapper.countOutboundOnTime(queryDTO);
        statistics.setOutboundRate(calculateRate(outboundCount, totalCount));
        
        // 计算上网率
        long onlineCount = orderMapper.countOnlineWithin24h(queryDTO);
        statistics.setOnlineRate(calculateRate(onlineCount, totalCount));
        
        // 计算妥投率
        long deliveryCount = orderMapper.countDeliveryWithin96h(queryDTO);
        statistics.setDeliveryRate(calculateRate(deliveryCount, totalCount));
        
        return statistics;
    }
    
    private double calculateRate(long numerator, long denominator) {
        if (denominator == 0) return 0.0;
        return Math.round((numerator * 100.0 / denominator) * 100) / 100.0;
    }
}
```

  

### 6. 定时任务设计

  

#### 6.1 轨迹查询定时任务

```Java
@Component
@Slf4j
public class TrackQueryJob {
    
    @Resource
    private TrackQueryService trackQueryService;
    
    @Scheduled(cron = "0 0 0,6,12,18 * * ?") // 每6小时执行
    public void autoQueryTrack() {
        log.info("开始自动轨迹查询任务");
        
        // 1. 查询需要自动更新的订单
        List<OmsOutboundOrder> orders = trackQueryService.getAutoQueryOrders();
        
        // 2. 分批处理，避免内存溢出
        Lists.partition(orders, 100).forEach(batch -> {
            batch.parallelStream().forEach(order -> {
                try {
                    trackQueryService.queryAndUpdateTrack(order);
                } catch (Exception e) {
                    log.error("查询轨迹失败，订单号：{}", order.getOutboundOrderNo(), e);
                }
            });
        });
        
        log.info("自动轨迹查询任务完成");
    }
}
```

  

#### 6.2 异常检测定时任务

```Java
@Component
@Slf4j
public class AbnormalDetectJob {
    
    @Resource
    private AbnormalDetectService abnormalDetectService;
    
    @Scheduled(cron = "0 0 * * * ?") // 每小时执行
    public void detectAbnormal() {
        log.info("开始异常检测任务");
        
        // 1. 检测实时变更
        abnormalDetectService.detectRealTimeChanges();
        
        // 2. 全量扫描未归档单据
        abnormalDetectService.scanAllUnarchived();
        
        log.info("异常检测任务完成");
    }
}
```

  

### 7. 关键配置

  

#### 7.1 应用配置 (application.yml)

```YAML
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/track_db
    username: root
    password: 123456
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  redis:
    host: localhost
    port: 6379
    database: 0

track:
  query:
    # 轨迹查询配置
    fedex:
      api-url: ${FEDEX_API_URL}
      api-key: ${FEDEX_API_KEY}
      secret: ${FEDEX_SECRET}
    track17:
      api-url: ${TRACK17_API_URL}
      api-key: ${TRACK17_API_KEY}
    
    # 查询频率配置
    auto-query-interval: 6h
    manual-query-timeout: 300s
    
  abnormal:
    # 异常规则配置
    rules:
      outbound-timeout-days: 3
      online-timeout-24h: 24
      online-timeout-48h: 48
      online-timeout-7d: 168
      logistics-stagnation-5d: 5
      logistics-stagnation-7d: 7
      logistics-stagnation-14d: 14
      delivery-timeout-96h: 96

job:
  track-query:
    enabled: true
    cron: "0 0 0,6,12,18 * * ?"
  abnormal-detect:
    enabled: true
    cron: "0 0 * * * ?"
```

  

### 8. 安全设计

  

#### 8.1 API安全

- 使用JWT进行接口认证
    
- 敏感操作记录操作日志
    
- 接口限流防止恶意请求
    
      
    

#### 8.2 数据安全

- 敏感数据加密存储
    
- 数据库连接池配置
    
- SQL注入防护
    
      
    

### 9. 监控与日志

  

#### 9.1 监控指标

- 接口响应时间
    
- 第三方API调用成功率
    
- 数据同步延迟
    
- 异常标签统计
    
      
    

#### 9.2 日志规范

```Java
@Slf4j
@Service
public class TrackQueryServiceImpl implements TrackQueryService {
    
    @Override
    public void queryTrack(OmsOutboundOrder order) {
        MDC.put("orderNo", order.getOutboundOrderNo());
        MDC.put("trackingNo", order.getTrackingNo());
        
        try {
            log.info("开始查询轨迹");
            // 业务逻辑...
            log.info("轨迹查询成功");
        } catch (Exception e) {
            log.error("轨迹查询失败", e);
            throw e;
        } finally {
            MDC.clear();
        }
    }
}
```

  

### 10. 部署架构

  

```Plain
├── 负载均衡层 (Nginx)
├── 应用服务器层 (Spring Boot集群)
├── 数据存储层
│   ├── MySQL主从集群
│   ├── Redis缓存集群
│   └── 消息队列集群
├── 定时任务层 (独立部署)
└── 监控报警层 (Prometheus + Grafana)
```

  

这个设计文档提供了完整的系统架构设计，包括数据库设计、核心流程、API接口和定时任务等关键部分。在实际开发过程中，需要根据具体需求进行调整和优化。