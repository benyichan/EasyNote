package com.xiaojiaoyin.easynote.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaojiaoyin.easynote.data.AppGraph
import com.xiaojiaoyin.easynote.domain.StatsAggregator
import com.xiaojiaoyin.easynote.ui.components.HeatmapGrid
import com.xiaojiaoyin.easynote.ui.theme.EasyThemeKind
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType

/**
 * flomo 式侧边抽屉：品牌 + 主题色点 → 统计三列大数字 → 热力图 →
 * 「全部笔记」主按钮 → 功能菜单（回顾/统计/设置）→ 全部标签列表。
 */
@Composable
fun SideDrawer(
    currentPageTag: String,
    onNavigate: (String) -> Unit,
    themeKind: EasyThemeKind,
    onThemeSelect: (EasyThemeKind) -> Unit,
) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current

    // 数据（响应式）：数据变化自动刷新，避免首次无数据时永久为 0
    val createdAt by AppGraph.memoRepository.observeAllCreatedAt().collectAsState(initial = emptyList())
    val tagCount by AppGraph.memoRepository.observeTagCount().collectAsState(initial = 0)
    val totalWords by AppGraph.memoRepository.observeTotalWordCount().collectAsState(initial = 0L)
    val tagsWithCount by AppGraph.memoRepository.observeTagsWithCount().collectAsState(initial = emptyList())
    val stats = remember(createdAt, tagCount, totalWords) {
        StatsAggregator.drawerStats(createdAt, tagCount, totalWords)
    }
    val heatmap = remember(createdAt) { StatsAggregator.heatmap(createdAt) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        // 品牌行 + 主题色点
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "EasyNote", style = t.screenTitle, color = c.textPrimary)
            Spacer(Modifier.weight(1f))
            EasyThemeKind.entries.forEach { kind ->
                val dot = when (kind) {
                    EasyThemeKind.FLOMO_LIGHT -> Color(0xFF26A69A)
                    EasyThemeKind.FLOMO_DARK -> Color(0xFF2BBBAD)
                    EasyThemeKind.PAPER_INK -> Color(0xFFB94A3A)
                }
                val selected = kind == themeKind
                Box(
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .size(20.dp)
                        .background(color = dot, shape = CircleShape)
                        .clickable { onThemeSelect(kind) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(color = Color.White, shape = CircleShape),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        // 统计四列大数字（点击进统计页）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigate("stats") },
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            DrawerStat("天数", stats.activeDays.toString())
            DrawerStat("笔记", stats.memoCount.toString())
            DrawerStat("标签", stats.tagCount.toString())
            DrawerStat("字数", formatWordCount(stats.totalWords))
        }
        Spacer(Modifier.height(16.dp))

        // 热力图
        HeatmapGrid(columns = heatmap)
        Spacer(Modifier.height(24.dp))

        // 「全部笔记」主按钮（flomo 绿色大胶囊选中态；标签筛选中时不亮）
        val notesSelected = currentPageTag == "notes"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (notesSelected) c.accent else c.surface,
                    shape = RoundedCornerShape(14.dp),
                )
                .border(
                    width = 1.dp,
                    color = if (notesSelected) c.accent else c.cardBorder,
                    shape = RoundedCornerShape(14.dp),
                )
                .clickable { onNavigate("notes") }
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "全部笔记", style = t.cardTitle, color = if (notesSelected) c.onAccent else c.textPrimary)
                Spacer(Modifier.weight(1f))
                Text(text = "›", style = t.cardTitle, color = if (notesSelected) c.onAccent else c.textTertiary)
            }
        }
        Spacer(Modifier.height(8.dp))

        // 功能菜单
        DrawerMenuItem(icon = Icons.Outlined.AutoAwesome, label = "随机回顾", selected = currentPageTag == "review") { onNavigate("review") }
        DrawerMenuItem(icon = Icons.Outlined.Insights, label = "统计", selected = currentPageTag == "stats") { onNavigate("stats") }
        DrawerMenuItem(icon = Icons.Outlined.Settings, label = "设置", selected = currentPageTag == "settings") { onNavigate("settings") }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = c.divider, thickness = 1.dp)
        Spacer(Modifier.height(12.dp))
        Text(text = "全部标签", style = t.label, color = c.textTertiary)
        Spacer(Modifier.height(6.dp))

        // 标签列表：点击按标签筛选（M3），当前筛选标签高亮
        tagsWithCount.forEach { tag ->
            val tagKey = "tag:${tag.name}"
            val selected = currentPageTag == tagKey
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (selected) c.accentSoft else androidx.compose.ui.graphics.Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable { onNavigate(tagKey) }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "#", style = t.cardTitle, color = if (selected) c.accent else c.textTertiary)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = tag.name,
                    style = t.body,
                    color = if (selected) c.accent else c.textPrimary,
                )
                Spacer(Modifier.weight(1f))
                Text(text = "${tag.memoCount}", style = t.secondary, color = c.textTertiary)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DrawerStat(label: String, value: String) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TextStyle(
                fontFamily = t.body.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
            ),
            color = c.textSecondary,
        )
        Spacer(Modifier.height(2.dp))
        Text(text = label, style = t.secondary, color = c.textTertiary)
    }
}

/** 字数格式化：超 1 万显示 x.x万 */
private fun formatWordCount(words: Long): String =
    if (words >= 10_000) {
        val w = words / 10_000.0
        if (w >= 100) "${w.toInt()}万" else "%.1f万".format(w)
    } else {
        words.toString()
    }

@Composable
private fun DrawerMenuItem(icon: ImageVector, label: String, selected: Boolean = false, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = if (selected) c.accent else c.textPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(text = label, style = t.body, color = if (selected) c.accent else c.textPrimary)
    }
}
