package com.xiaojiaoyin.easynote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.xiaojiaoyin.easynote.domain.StatsAggregator
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType

/**
 * GitHub 风格热力图（对齐竞品截图）：
 * 顶部月份轴、左侧周一~周日标签、7 行×N 列格子铺满、右下 Less→More 五档图例。
 */
@Composable
fun HeatmapGrid(
    columns: List<List<StatsAggregator.DayHeat>>,
    modifier: Modifier = Modifier,
) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    val weekLabels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    Column(modifier = modifier.fillMaxWidth()) {
        // 月份轴（列首月份变化处标注）
        Row(modifier = Modifier.fillMaxWidth().padding(start = 30.dp)) {
            columns.forEachIndexed { i, week ->
                val first = week.firstOrNull()?.date
                val prev = if (i > 0) columns[i - 1].firstOrNull()?.date else null
                val label = if (first != null && prev?.monthValue != first.monthValue) "${first.monthValue}月" else ""
                Text(
                    text = label,
                    style = t.label,
                    color = c.textTertiary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // 左侧周标签 + 格子网格
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.width(30.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                weekLabels.forEach { w ->
                    Text(
                        text = w,
                        style = t.label,
                        color = c.textTertiary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                (0..6).forEach { dayIdx ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        columns.forEach { week ->
                            val day = week.getOrNull(dayIdx) ?: return@forEach
                            val color = when {
                                day.count <= 0 -> c.heatEmpty
                                day.count == 1 -> c.heatLow
                                day.count <= 3 -> c.heatMid
                                else -> c.accent
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        // Less → More 图例（右下对齐）
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 30.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Less", style = t.label, color = c.textTertiary)
            listOf(c.heatEmpty, c.heatLow, c.heatMid, c.accent, c.accent).forEach { color ->
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(text = "More", style = t.label, color = c.textTertiary)
        }
    }
}
