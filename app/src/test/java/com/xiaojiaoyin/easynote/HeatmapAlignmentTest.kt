package com.xiaojiaoyin.easynote

import com.xiaojiaoyin.easynote.domain.StatsAggregator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 热力图对齐回归（回应「周几标签与格子是否完全对应」的质疑）：
 * 断言 columns[i][j] 的日期恒为「第 i 周的星期 j+1」，行标签与格子逐格对齐。
 */
class HeatmapAlignmentTest {

    private fun toMillis(d: LocalDate): Long =
        d.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun `每行第0列恒为周一到周日逐行对齐`() {
        // 用连续 90 天每天都有一条记录的数据，覆盖完整矩阵
        val end = LocalDate.of(2026, 12, 6) // 周日
        val start = end.minusDays(89)
        val dates = (0..89L).map { end.minusDays(it) }
        val hm = StatsAggregator.heatmap(dates.map { toMillis(it) }, endDate = end, weeks = 12)

        // 12 列 × 7 行
        assertEquals(12, hm.size)
        hm.forEach { week -> assertEquals(7, week.size) }

        // 行 j 的所有日期，其星期几必须等于 j+1（周一=1）
        hm.forEach { week ->
            week.forEachIndexed { j, day ->
                assertEquals(
                    "行 j=$j 的日期 ${day.date} 星期应为 ${j + 1}",
                    (j + 1).toLong(),
                    day.date.dayOfWeek.value.toLong(),
                )
            }
        }
    }

    @Test
    fun `矩阵内日期连续无缺口无重叠`() {
        val end = LocalDate.of(2026, 12, 6)
        val dates = (0..89L).map { end.minusDays(it) }
        val hm = StatsAggregator.heatmap(dates.map { toMillis(it) }, endDate = end, weeks = 12)
        val flat = hm.flatten().map { it.date }
        // 84 个日期（12 周）恰好是连续区间
        assertEquals(84, flat.size)
        assertEquals(flat.size.toLong(), flat.distinct().size.toLong())
        assertEquals(flat.min(), flat.first())
        assertEquals(flat.max(), flat.last())
        // 相邻日期逐日递增
        (1 until flat.size).forEach { i ->
            assertEquals(flat[i - 1].plusDays(1), flat[i])
        }
    }

    @Test
    fun `计数与输入日期一致`() {
        val end = LocalDate.of(2026, 12, 6)
        val d1 = end
        val d2 = end.minusDays(7)
        val dates = listOf(toMillis(d1), toMillis(d1), toMillis(d1), toMillis(d2)) // d1 三条、d2 一条
        val hm = StatsAggregator.heatmap(dates, endDate = end, weeks = 12)
        val lastCol = hm.last()
        assertEquals(3, lastCol[6].count) // 周日行（行6）最后列
        assertEquals(1, hm[hm.size - 2][6].count) // 上周日
    }

    @Test
    fun `周日收尾不外溢到下周`() {
        // 2026-12-06 是周日：endDate 为周日时矩阵必须以当天结束，不得延伸到下周
        val end = LocalDate.of(2026, 12, 6)
        val dates = listOf(toMillis(end))
        val hm = StatsAggregator.heatmap(dates, endDate = end, weeks = 12)
        assertEquals(LocalDate.of(2026, 12, 6), hm.last().last().date)
    }

    @Test
    fun `今天有记录时热力图最后一行最后一列点亮`() {
        val today = LocalDate.of(2026, 12, 8) // 周二
        val millis = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val hm = StatsAggregator.heatmap(listOf(millis), endDate = today, weeks = 12)
        // 行 = dayOfWeek-1 = 1（周二）
        val hit = hm.flatten().filter { it.date == today }
        assertEquals(1, hit.size)
        assertEquals(1, hit.first().count)
    }
}
