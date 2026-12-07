package com.xiaojiaoyin.easynote.ui.trash

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xiaojiaoyin.easynote.data.AppGraph
import com.xiaojiaoyin.easynote.domain.TimeFormat
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType
import kotlinx.coroutines.launch

/**
 * 回收站（M7）：软删除的笔记可恢复或彻底删除。
 */
@Composable
fun TrashScreen(onMenuClick: () -> Unit = {}) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    val scope = rememberCoroutineScope()
    val trashed by AppGraph.memoRepository.observeTrashed().collectAsState(initial = emptyList())

    LazyColumn(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Filled.Menu, contentDescription = "菜单", tint = c.textPrimary)
                }
                Spacer(Modifier.width(4.dp))
                Text(text = "回收站", style = t.screenTitle, color = c.textPrimary)
            }
            Spacer(Modifier.height(12.dp))
        }
        if (trashed.isEmpty()) {
            item {
                Spacer(Modifier.height(56.dp))
                Text(text = "回收站是空的", style = t.secondary, color = c.textTertiary)
            }
        } else {
            items(trashed, key = { it.id }) { memo ->
                val title = memo.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = c.surface, shape = RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text(text = TimeFormat.format(memo.deletedAt ?: memo.createdAt), style = t.secondary, color = c.textTertiary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = title.ifBlank { "(空)" },
                        style = t.body,
                        color = c.textPrimary,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "恢复",
                            style = t.label,
                            color = c.accent,
                            modifier = Modifier
                                .background(color = c.accentSoft, shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    scope.launch {
                                        AppGraph.memoRepository.restore(memo.id, System.currentTimeMillis())
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        Text(
                            text = "彻底删除",
                            style = t.label,
                            color = c.textSecondary,
                            modifier = Modifier
                                .background(color = c.divider, shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    scope.launch {
                                        AppGraph.memoRepository.deleteHard(memo.id)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
