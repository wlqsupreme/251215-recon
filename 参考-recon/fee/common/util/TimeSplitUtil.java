package org.bsq.tms.fee.common.util;


import org.bsq.tms.fee.modules.ecang.domain.dto.TimeRangeDTO;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TimeSplitUtil {
    /**
     * 将开始时间到当前时间按每两个小时进行拆分
     * @param startTime 开始时间
     * @return 时间区间列表
     */
    public static List<TimeRangeDTO> splitTimeByTwoHours(String startTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime start =  LocalDateTime.parse(startTime, formatter);
        return splitTimeByTwoHours(start, LocalDateTime.now());
    }

    public static List<TimeRangeDTO> splitTimeByTwoHours(String startTime, String endTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime start =  LocalDateTime.parse(startTime, formatter);
        LocalDateTime end =  LocalDateTime.parse(endTime, formatter);
        return splitTimeByTwoHours(start, end);
    }

    /**
     * 将开始时间到结束时间按每两个小时进行拆分
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 时间区间列表
     */
    public static List<TimeRangeDTO> splitTimeByTwoHours(LocalDateTime startTime, LocalDateTime endTime) {
        List<TimeRangeDTO> timeRanges = new ArrayList<>();

        LocalDateTime currentStart = startTime;

        while (currentStart.isBefore(endTime)) {
            // 计算当前区间的结束时间（当前开始时间 + 2小时 - 1秒）
            LocalDateTime currentEnd = currentStart.plusHours(1).minusSeconds(1);

            // 如果计算出的结束时间超过了实际结束时间，则使用实际结束时间
            if (currentEnd.isAfter(endTime)) {
                currentEnd = endTime;
            }

            timeRanges.add(new TimeRangeDTO(currentStart, currentEnd));

            // 下一个区间的开始时间是当前结束时间 + 1秒
            currentStart = currentEnd.plusSeconds(1);

            // 如果下一个开始时间已经超过结束时间，则退出循环
            if (currentStart.isAfter(endTime)) {
                break;
            }
        }

        return timeRanges;
    }
}
