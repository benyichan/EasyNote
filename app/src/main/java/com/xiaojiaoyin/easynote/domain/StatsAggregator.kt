package com.xiaojiaoyin.easynote.domain

import java.time.LocalDate

/**
 * 抽屉/统计页聚合纯函数（可 JVM 单测）：
 * 笔记数 / 标签数 / 记录天数 / 热力图按天计数，全部由 createdAt 派生。
 */
object StatsAggregator {

    /** 抽屉顶部四列大数字（对齐竞品：天数/笔记/标签/字数） */
    data class DrawerStats(
        val memoCount: Int,
        val tagCount: Int,
        val activeDays: Int, // 有记录的自然日数
        val totalWords: Long, // 全部笔记字符数
    )

    /** 连续记录天数（含今天或昨天为锚；口径：从今天/昨天往前连续有记录的自然日数） */
    fun streakDays(createdAtList: List<Long>, today: LocalDate = LocalDate.now()): Int {
        val days = createdAtList.map { TimeFormat.toDate(it) }.toSet()
        if (days.isEmpty()) return 0
        var cursor = if (days.contains(today)) today else today.minusDays(1)
        if (!days.contains(cursor)) return 0
        var streak = 0
        while (days.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** 热力图单日数据 */
    data class DayHeat(
        val date: LocalDate,
        val count: Int,
    )

    /** 由 createdAt 列表 + 总字数算四列摘要（activeDays = 去重自然日） */
    fun drawerStats(createdAtList: List<Long>, tagCount: Int, totalWords: Long): DrawerStats {
        val days = createdAtList.map { TimeFormat.toDate(it) }.toSet()
        return DrawerStats(
            memoCount = createdAtList.size,
            tagCount = tagCount,
            activeDays = days.size,
            totalWords = totalWords,
        )
    }

    /**
     * 热力图：以 endDate（含）往前推 weeks 周，对齐到周一为首列；
     * 返回按列（周）分组的数据，无记录日 count=0。
     */
    fun heatmap(createdAtList: List<Long>, endDate: LocalDate = LocalDate.now(), weeks: Int = 12): List<List<DayHeat>> {
        val counts = createdAtList
            .map { TimeFormat.toDate(it) }
            .groupingBy { it }
            .eachCount()
        // 结尾对齐到本周周日，起点对齐到 (weeks-1) 周前的周一
        val end = endDate.plusDays((7 - endDate.dayOfWeek.value).toLong() % 7) // 本周日（周日当天=自己）
        val start = end.minusDays((weeks * 7 - 1).toLong())
        val columns = mutableListOf<List<DayHeat>>()
        var cursor = start
        while (cursor <= end) {
            val week = (0..6).map { offset ->
                val d = cursor.plusDays(offset.toLong())
                DayHeat(date = d, count = counts[d] ?: 0)
            }
            columns.add(week)
            cursor = cursor.plusDays(7)
        }
        return columns
    }
}
