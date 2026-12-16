package com.inspirations.app.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Dates {
    private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun today(): LocalDate = LocalDate.now()

    fun todayIso(): String = today().toString()

    fun iso(date: LocalDate): String = date.format(isoFormatter)

    fun parse(iso: String?): LocalDate? = runCatching { LocalDate.parse(iso, isoFormatter) }.getOrNull()

    fun parseOrToday(iso: String?): LocalDate = parse(iso) ?: today()

    fun safe(year: Int, month: Int, day: Int): LocalDate = runCatching { LocalDate.of(year, month, day) }
        .getOrElse { LocalDate.of(year, month, 1) }

    fun weekdayShort(date: LocalDate): String = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }

    fun weekdaySingle(date: LocalDate): String = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "一"
        DayOfWeek.TUESDAY -> "二"
        DayOfWeek.WEDNESDAY -> "三"
        DayOfWeek.THURSDAY -> "四"
        DayOfWeek.FRIDAY -> "五"
        DayOfWeek.SATURDAY -> "六"
        DayOfWeek.SUNDAY -> "日"
    }

    fun monthDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

    fun monthDay(iso: String?): String = parse(iso)?.let { monthDay(it) } ?: "未设置"

    fun fullDate(date: LocalDate): String = "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

    fun fullDate(iso: String?): String = parse(iso)?.let { fullDate(it) } ?: "未设置"

    fun shortDate(iso: String?): String = parse(iso)?.let { "${it.monthValue}月${it.dayOfMonth}日" } ?: "未设置"

    fun monthTitle(month: YearMonth): String = "${month.year}年${month.monthValue}月"

    fun monthEnglish(month: YearMonth): String = when (month.monthValue) {
        1 -> "JANUARY"
        2 -> "FEBRUARY"
        3 -> "MARCH"
        4 -> "APRIL"
        5 -> "MAY"
        6 -> "JUNE"
        7 -> "JULY"
        8 -> "AUGUST"
        9 -> "SEPTEMBER"
        10 -> "OCTOBER"
        11 -> "NOVEMBER"
        else -> "DECEMBER"
    }

    fun relativeDay(iso: String?, today: LocalDate = today()): String {
        val date = parse(iso) ?: return "未设置"
        return when (date) {
            today -> "今天"
            today.plusDays(1) -> "明天"
            today.minusDays(1) -> "昨天"
            today.plusDays(2) -> "后天"
            else -> if (date.year == today.year) "${date.monthValue}月${date.dayOfMonth}日"
            else "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
        }
    }

    fun timeLabel(timestamp: Long): String {
        val time = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalTime()
        return "%02d:%02d".format(time.hour, time.minute)
    }

    fun dateTimeLabel(timestamp: Long): String {
        val dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        return "${dateTime.monthValue}月${dateTime.dayOfMonth}日 ${timeLabel(timestamp)}"
    }

    fun fileStamp(): String {
        val now = java.time.LocalDateTime.now()
        return "%04d%02d%02d-%02d%02d".format(now.year, now.monthValue, now.dayOfMonth, now.hour, now.minute)
    }
}
