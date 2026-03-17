package org.bsq.tms.fee.common.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

public class DateUtils {

    private static final DateTimeFormatter YYYY_MM_DD_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter YYYY_MM_DD_HH_MM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 将LocalDateTime格式化为字符串 (yyyy-MM-dd)
     */
    public static String formatToString(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.format(YYYY_MM_DD_FORMATTER);
    }

    // Date类型,格式日期为2025-01-01
    public static String formatDate(Date date) {
        if (date == null) {
            return null;
        }
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault())
                .format(YYYY_MM_DD_FORMATTER);
    }

    /**
     * 将LocalDateTime格式化为字符串 (yyyy-MM-dd HH:mm)
     */
    public static String formatToDateTimeString(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.format(YYYY_MM_DD_HH_MM_FORMATTER);
    }

    // ==================== 获取当天开始时间 ====================

    /**
     * 获取指定日期的开始时间 (00:00:00) - LocalDateTime版本
     * @param dateTime 输入日期时间
     * @return 当天的开始时间
     */
    public static LocalDateTime getStartOfDay(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.toLocalDate().atStartOfDay();
    }

    /**
     * 获取指定日期的开始时间 (00:00:00) - Date版本
     * @param date 输入日期
     * @return 当天的开始时间
     */
    public static Date getStartOfDay(Date date) {
        if (date == null) {
            return null;
        }
        LocalDateTime localDateTime = date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        LocalDateTime startOfDay = getStartOfDay(localDateTime);
        return Date.from(startOfDay.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 获取今天的开始时间 (00:00:00)
     * @return 今天的开始时间
     */
    public static LocalDateTime getStartOfToday() {
        return LocalDate.now().atStartOfDay();
    }

    // ==================== 获取当天结束时间 ====================

    /**
     * 获取指定日期的结束时间 (23:59:59.999999999) - LocalDateTime版本
     * @param dateTime 输入日期时间
     * @return 当天的结束时间
     */
    public static LocalDateTime getEndOfDay(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.toLocalDate().atTime(LocalTime.MAX);
    }

    /**
     * 获取指定日期的结束时间 (23:59:59.999) - Date版本
     * 注意：Date的精度是毫秒，所以使用LocalTime.MAX会丢失纳秒精度
     * @param date 输入日期
     * @return 当天的结束时间
     */
    public static Date getEndOfDay(Date date) {
        if (date == null) {
            return null;
        }
        LocalDateTime localDateTime = date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        LocalDateTime endOfDay = getEndOfDay(localDateTime);
        return Date.from(endOfDay.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 获取今天的结束时间 (23:59:59.999999999)
     * @return 今天的结束时间
     */
    public static LocalDateTime getEndOfToday() {
        return LocalDate.now().atTime(LocalTime.MAX);
    }

    // ==================== 其他实用方法 ====================

    /**
     * Date转换为LocalDateTime
     * @param date 输入日期
     * @return LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(Date date) {
        if (date == null) {
            return null;
        }
        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    /**
     * LocalDateTime转换为Date
     * @param dateTime 输入日期时间
     * @return Date
     */
    public static Date toDate(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 获取指定日期的开始时间字符串 (yyyy-MM-dd 00:00)
     * @param dateTime 输入日期时间
     * @return 格式化后的开始时间字符串
     */
    public static String getStartOfDayString(LocalDateTime dateTime) {
        LocalDateTime startOfDay = getStartOfDay(dateTime);
        return formatToDateTimeString(startOfDay);
    }

    /**
     * 获取指定日期的结束时间字符串 (yyyy-MM-dd 23:59)
     * @param dateTime 输入日期时间
     * @return 格式化后的结束时间字符串
     */
    public static String getEndOfDayString(LocalDateTime dateTime) {
        LocalDateTime endOfDay = getEndOfDay(dateTime);
        return formatToDateTimeString(endOfDay);
    }

    // 获取当天开始时间，如果解析失败返回 null
    public static Date getStartOfDay(String date) {
        try {
            LocalDate localDate = LocalDate.parse(date, YYYY_MM_DD_FORMATTER);
            return Date.from(localDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant());
        } catch (Exception e) {
            return null;
        }
    }

    // 获取当天结束时间，如果解析失败返回 null
    public static Date getEndOfDay(String date) {
        try {
            LocalDate localDate = LocalDate.parse(date, YYYY_MM_DD_FORMATTER);
            return Date.from(localDate.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant());
        } catch (Exception e) {
            return null;
        }
    }

    // 获取当天开始时间（00:00:00），返回Date类型
    public static Date getStartOfDay1(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return Date.from(dateTime.toLocalDate().atStartOfDay().atZone(ZoneId.systemDefault()).toInstant());
    }

    // 获取当天结束时间（23:59:59.999），返回Date类型
    public static Date getEndOfDay1(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return Date
                .from(dateTime.toLocalDate().atTime(23, 59, 59, 999000000).atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 将Date格式化为字符串 (yyyy-MM-dd)
     */
    public static String date2StrDate(Date date) {
        if (date == null) {
            return null;
        }
        // 将Date转换为LocalDateTime后再格式化
        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
                .format(YYYY_MM_DD_FORMATTER);
    }

    /**
     * 将LocalDate格式化为字符串 (yyyy-MM-dd)
     */
    public static String localDate2StrDate(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.format(YYYY_MM_DD_FORMATTER);
    }
}
