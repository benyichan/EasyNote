package com.xiaojiaoyin.easynote.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xiaojiaoyin.easynote.data.AppGraph
import com.xiaojiaoyin.easynote.domain.StatsAggregator
import com.xiaojiaoyin.easynote.domain.TimeFormat
import com.xiaojiaoyin.easynote.ui.components.HeatmapGrid
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType

/**
 * M5 统计页真身：四列摘要 + 热力图 + 连续天数 + 最常访问 Top10。
 * 数据与抽屉同源（响应式 Flow）。
 */
@Composable
fun StatsScreen(onMenuClick: () -> Unit = {}) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current

    val createdAt by AppGraph.memoRepository.observeAllCreatedAt().collectAsState(initial = emptyList())
    val tagCount by AppGraph.memoRepository.observeTagCount().collectAsState(initial = 0)
    val totalWords by AppGraph.memoRepository.observeTotalWordCount().collectAsState(initial = 0L)
    val topViewed by AppGraph.memoRepository.topViewedFlow().collectAsState(initial = emptyList())

    val stats = StatsAggregator.drawerStats(createdAt, tagCount, totalWords)
    val heatmap = StatsAggregator.heatmap(createdAt)
    val streak = StatsAggregator.streakDays(createdAt)

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Filled.Menu, contentDescription = "菜单", tint = c.textPrimary)
                }
                Spacer(Modifier.width(4.dp))
                Text(text = "统计", style = t.screenTitle, color = c.textPrimary)
            }
            Spacer(Modifier.height(12.dp))
        }

        // 热力图卡
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = c.surface, shape = RoundedCornerShape(14.dp))
                    .padding(16.dp),
            ) {
                Text(text = "记录热力", style = t.cardTitle, color = c.textPrimary)
                Spacer(Modifier.height(12.dp))
                HeatmapGrid(columns = heatmap)
            }
        }
        item { Spacer(Modifier.height(12.dp)) }

        // 指标卡：四格
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCell("总笔记", stats.memoCount.toString(), Modifier.weight(1f))
                StatCell("标签", stats.tagCount.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCell("总字符", stats.totalWords.toString(), Modifier.weight(1f))
                StatCell("连续天数", streak.toString(), Modifier.weight(1f))
            }
        }
        item { Spacer(Modifier.height(12.dp)) }

        // 记录天数
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = c.surface, shape = RoundedCornerShape(14.dp))
                    .padding(16.dp),
            ) {
                Row {
                    Text(text = "记录天数", style = t.cardTitle, color = c.textPrimary)
                    Spacer(Modifier.weight(1f))
                    Text(text = "${stats.activeDays} 天", style = t.cardTitle, color = c.accent)
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }

        // 最常访问 Top10
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = c.surface, shape = RoundedCornerShape(14.dp))
                    .padding(16.dp),
            ) {
                Text(text = "最常访问", style = t.cardTitle, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                if (topViewed.isEmpty()) {
                    Text(text = "打开笔记详情后会在这里统计", style = t.secondary, color = c.textTertiary)
                } else {
                    topViewed.forEachIndexed { i, memo ->
                        val title = memo.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = "${i + 1}.", style = t.body, color = c.accent)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = title.ifBlank { "(无标题)" },
                                style = t.body,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Text(text = "${memo.viewCount} 次", style = t.secondary, color = c.textTertiary)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    Column(
        modifier = modifier
            .background(color = c.surface, shape = RoundedCornerShape(14.dp))
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = t.screenTitle, color = c.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(text = label, style = t.secondary, color = c.textTertiary)
    }
}
