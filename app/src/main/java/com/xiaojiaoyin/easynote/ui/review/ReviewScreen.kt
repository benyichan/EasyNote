package com.xiaojiaoyin.easynote.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.xiaojiaoyin.easynote.R
import com.xiaojiaoyin.easynote.data.AppGraph
import com.xiaojiaoyin.easynote.data.db.entity.MemoEntity
import com.xiaojiaoyin.easynote.domain.TimeFormat
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType
import kotlinx.coroutines.launch

/**
 * M7 随机回顾：久未访问优先随机抽一条，查看即计访问数（影响「最常访问」与下次回顾权重）。
 */
@Composable
fun ReviewScreen(onMenuClick: () -> Unit = {}, onOpenMemo: (Long) -> Unit = {}) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf<MemoEntity?>(null) }
    var loaded by remember { mutableStateOf(false) }

    fun pick() {
        scope.launch {
            current = AppGraph.memoRepository.pickRandomForReview()
            loaded = true
        }
    }

    LaunchedEffect(Unit) { pick() }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Filled.Menu, contentDescription = "菜单", tint = c.textPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text(text = "随机回顾", style = t.screenTitle, color = c.textPrimary)
        }
        Spacer(Modifier.height(20.dp))

        val memo = current
        if (!loaded) {
            Text(text = "加载中...", style = t.secondary, color = c.textTertiary)
        } else if (memo == null) {
            Text(text = "还没有可回顾的笔记\n先记录几条吧", style = t.secondary, color = c.textTertiary)
        } else {
            // 回顾卡片
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = c.surface, shape = RoundedCornerShape(16.dp))
                    .clickable {
                        // 点开即计访问，并跳详情
                        val id = memo.id
                        scope.launch { AppGraph.memoRepository.recordView(id, System.currentTimeMillis()) }
                        onOpenMemo(id)
                    }
                    .padding(20.dp),
            ) {
                Text(text = TimeFormat.format(memo.createdAt), style = t.secondary, color = c.textTertiary)
                Spacer(Modifier.height(12.dp))
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        TextView(ctx).apply {
                            typeface = ResourcesCompat.getFont(ctx, R.font.misans_regular)
                            setTextColor(android.graphics.Color.parseColor("#1F2329"))
                            textSize = 15f
                        }
                    },
                    update = { tv ->
                        AppGraph.markwon.setMarkdown(
                            tv,
                            com.xiaojiaoyin.easynote.domain.MemoParser.normalizeForRender(
                                com.xiaojiaoyin.easynote.domain.MemoParser.stripTags(memo.content),
                            ),
                        )
                    },
                )
            }
            Spacer(Modifier.height(20.dp))

            // 换一条
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = c.accent, shape = RoundedCornerShape(14.dp))
                    .clickable { pick() }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "换一条", style = t.cardTitle, color = c.onAccent)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "越久没打开的笔记越容易被抽到；查看会累积「最常访问」次数。",
                style = t.secondary,
                color = c.textTertiary,
            )
        }
        Spacer(Modifier.weight(1f))
    }
}
