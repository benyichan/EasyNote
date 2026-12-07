package com.xiaojiaoyin.easynote.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xiaojiaoyin.easynote.data.AppGraph
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType
import kotlinx.coroutines.launch

/**
 * 设置页（M7 数据管理）：Markdown 导出 / JSON 备份 / 回收站入口 / 存储说明。
 */
@Composable
fun SettingsScreen(
    onMenuClick: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Filled.Menu, contentDescription = "菜单", tint = c.textPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text(text = "设置", style = t.screenTitle, color = c.textPrimary)
        }
        Spacer(Modifier.height(16.dp))

        SettingGroup("数据管理") {
            SettingItem("导出全部笔记（Markdown）") {
                scope.launch { AppGraph.dataManager.exportMarkdown() }
            }
            SettingItem("备份全部数据（JSON）") {
                scope.launch { AppGraph.dataManager.backupJson() }
            }
            SettingItem("打开回收站", onClick = onOpenTrash)
        }
        Spacer(Modifier.height(16.dp))

        SettingGroup("存储说明") {
            Text(
                text = "所有数据 100% 保存在本机：\n\n" +
                    "· 数据库：应用私有目录（防误删）\n" +
                    "· 导出/备份：/sdcard/EasyNote/（文件管理器可直接访问）\n\n" +
                    "建议定期导出 Markdown 作为异地备份。删除 App 不会影响 /sdcard/EasyNote/ 中已导出的文件。",
                style = t.secondary,
                color = c.textSecondary,
                modifier = Modifier.padding(12.dp),
            )
        }
        Spacer(Modifier.height(16.dp))

        SettingGroup("关于") {
            Text(
                text = "EasyNote v0.1.0\nflomo 风格的本地 Markdown 卡片笔记",
                style = t.secondary,
                color = c.textSecondary,
                modifier = Modifier.padding(12.dp),
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable () -> Unit) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = c.surface, shape = RoundedCornerShape(14.dp))
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = t.label,
            color = c.textTertiary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
        content()
    }
}

@Composable
private fun SettingItem(label: String, onClick: (() -> Unit)? = null) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = t.body, color = c.textPrimary)
        Spacer(Modifier.weight(1f))
        if (onClick != null) {
            Text(text = "›", style = t.cardTitle, color = c.textTertiary)
        }
    }
}
