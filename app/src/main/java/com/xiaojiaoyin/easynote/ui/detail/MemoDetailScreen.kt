package com.xiaojiaoyin.easynote.ui.detail

import android.graphics.Color
import android.text.method.LinkMovementMethod
import android.widget.TextView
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import com.xiaojiaoyin.easynote.R
import com.xiaojiaoyin.easynote.data.AppGraph
import com.xiaojiaoyin.easynote.domain.TimeFormat
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tasklist.TaskListPlugin
import kotlinx.coroutines.launch

/** TextFieldState 整体替换内容（官方无 setText，用 edit{} 组合） */
private fun TextFieldState.replaceWith(text: String) {
    edit {
        clearText()
        append(text)
    }
}

/**
 * M2 笔记详情：Markwon 完整 Markdown 渲染（表格/任务列表/删除线）+ 编辑双模式切换。
 * 打开即计访问数（「最常访问」统计源）；支持删除。
 */
@Composable
fun MemoDetailScreen(memoId: Long, onClose: () -> Unit, onOpenMemo: (Long) -> Unit = {}) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = AppGraph.memoRepository

    val memo by repo.observeById(memoId).collectAsState(initial = null)
    // 反向链接（M3）：哪些笔记引用了当前笔记
    val backlinks by repo.observeBacklinks(memoId).collectAsState(initial = emptyList())
    var previewMode by remember { mutableStateOf(true) }
    // 进入编辑模式时以当前内容构造；null = 不在编辑
    var editState by remember { mutableStateOf<TextFieldState?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // 打开即记访问 +1（「最常访问」口径）
    LaunchedEffect(memoId) {
        repo.recordView(memoId, System.currentTimeMillis())
    }

    // 渲染器全局唯一（AppGraph），时间线与详情严格同源，避免插件配置漂移
    val markwon = AppGraph.markwon

    fun exitEditAndSave() {
        val st = editState ?: return
        val newText = st.text.toString()
        if (newText != memo?.content) {
            scope.launch { repo.update(memoId, newText, System.currentTimeMillis()) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        // 顶栏：返回 / 时间 / 模式切换 / 删除
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (!previewMode) exitEditAndSave()
                onClose()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = c.textPrimary)
            }
            Spacer(Modifier.width(4.dp))
            memo?.let { m ->
                Text(text = TimeFormat.format(m.createdAt), style = t.secondary, color = c.textTertiary)
            }
            Spacer(Modifier.weight(1f))
            // 预览/编辑 单按钮切换
            val label = if (previewMode) "编辑" else "预览"
            val icon = if (previewMode) Icons.Filled.Edit else Icons.Filled.Visibility
            Box(
                modifier = Modifier
                    .background(color = c.accentSoft, shape = RoundedCornerShape(12.dp))
                    .clickable {
                        if (previewMode) {
                            editState = TextFieldState(memo?.content ?: "")
                            previewMode = false
                        } else {
                            exitEditAndSave()
                            previewMode = true
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(text = label, style = t.label, color = c.accent)
                }
            }
            Spacer(Modifier.width(8.dp))
            // 分享图（M6）
            IconButton(onClick = {
                memo?.let { m ->
                    val appCtx = context.applicationContext
                    Thread { com.xiaojiaoyin.easynote.share.ShareCard.shareMemo(appCtx, m) }.start()
                }
            }) {
                Icon(
                    androidx.compose.material.icons.Icons.Filled.Share,
                    contentDescription = "分享",
                    tint = c.textTertiary,
                )
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(Icons.Filled.Delete, contentDescription = "删除", tint = c.textTertiary)
            }
        }
        Spacer(Modifier.height(8.dp))

        val current = memo
        if (current == null) {
            Spacer(Modifier.height(40.dp))
            return@Column
        }

        if (previewMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Markwon 完整渲染
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        TextView(ctx).apply {
                            typeface = ResourcesCompat.getFont(ctx, R.font.misans_regular)
                            setTextColor(Color.parseColor("#1F2329"))
                            textSize = 16f
                            // 不设 movementMethod：双链渲染为链接样式但不触发系统打开（跳转由反链区块承载）
                            movementMethod = null
                        }
                    },
                    update = { tv ->
                        // 与时间线同口径：剥标签 + 表格块空行补全
                        markwon.setMarkdown(
                            tv,
                            com.xiaojiaoyin.easynote.domain.MemoParser.normalizeForRender(
                                com.xiaojiaoyin.easynote.domain.MemoParser.stripTags(current.content),
                            ),
                        )
                    },
                )
                // 反向链接区块
                if (backlinks.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "被引用于 ${backlinks.size} 篇",
                        style = t.label,
                        color = c.textTertiary,
                    )
                    Spacer(Modifier.height(8.dp))
                    backlinks.forEach { back ->
                        val title = back.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(color = c.surface, shape = RoundedCornerShape(10.dp))
                                .clickable { onOpenMemo(back.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = title.ifBlank { "(无标题)" },
                                style = t.body,
                                color = c.accent,
                                maxLines = 1,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(text = "›", style = t.cardTitle, color = c.textTertiary)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        } else {
            val st = editState ?: TextFieldState(current.content).also { editState = it }
            Column(modifier = Modifier.fillMaxSize()) {
                BasicTextField(
                    state = st,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    textStyle = TextStyle(
                        fontFamily = t.body.fontFamily,
                        fontSize = t.body.fontSize,
                        lineHeight = t.body.lineHeight,
                        color = c.textPrimary,
                    ),
                    cursorBrush = SolidColor(c.accent),
                )
                Spacer(Modifier.height(10.dp))
                // 保存并预览
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = c.accent, shape = RoundedCornerShape(12.dp))
                        .clickable {
                            val newText = st.text.toString()
                            if (newText != current.content) {
                                scope.launch { repo.update(memoId, newText, System.currentTimeMillis()) }
                            }
                            previewMode = true
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "保存并预览", style = t.cardTitle, color = c.onAccent)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = "删除这条笔记？", style = t.cardTitle, color = c.textPrimary) },
            text = { Text(text = "笔记将移入回收站，可随时恢复", style = t.secondary, color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repo.trash(memoId, System.currentTimeMillis())
                        showDeleteDialog = false
                        onClose()
                    }
                }) { Text(text = "移入回收站", color = c.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(text = "取消", color = c.textSecondary) }
            },
        )
    }
}
