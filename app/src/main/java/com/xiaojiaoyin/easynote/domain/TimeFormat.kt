package com.xiaojiaoyin.easynote.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 时间线时间格式化纯函数（可单测）：
 * 同一天 →「今天 14:20」；昨天 →「昨天 14:20」；今年 →「12月6日 14:20」；跨年 →「2025年12月6日」
 */
object TimeFormat {

    fun format(epochMillis: Long, now: LocalDateTime = LocalDateTime.now()): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault())
        val today = now.toLocalDate()
        val date = dt.toLocalDate()
        val hm = "%02d:%02d".format(dt.hour, dt.minute)
        return when {
            date == today -> "今天 $hm"
            date == today.minusDays(1) -> "昨天 $hm"
            date.year == today.year -> "${date.monthValue}月${date.dayOfMonth}日 $hm"
            else -> "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
        }
    }

    /** 供热力图/筛选器使用的 LocalDate 换算 */
    fun toDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
}
