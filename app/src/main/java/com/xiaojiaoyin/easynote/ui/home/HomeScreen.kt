package com.xiaojiaoyin.easynote.ui.home

import android.widget.TextView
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import com.xiaojiaoyin.easynote.R
import com.xiaojiaoyin.easynote.data.AppGraph
import com.xiaojiaoyin.easynote.data.db.entity.MemoEntity
import com.xiaojiaoyin.easynote.domain.MemoParser
import com.xiaojiaoyin.easynote.domain.TimeFormat
import com.xiaojiaoyin.easynote.ui.detail.MemoDetailScreen
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 首页 = 记录流（M1+M4）：
 * 顶部菜单 + 常驻搜索框（实时 LIKE 筛选，防抖 300ms）+ 卡片时间线（Markdown 渲染）+
 * 底部输入栏（回车换行 / 工具行 # 标签 / 发送），对齐竞品形态。
 */
@Composable
fun HomeScreen(
    filterTag: String? = null,
    onClearFilter: () -> Unit = {},
    onMenuClick: () -> Unit = {},
) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val feed by AppGraph.memoRepository.observeFeed().collectAsState(initial = emptyList())
    val textState = rememberTextFieldState()
    val searchState = rememberTextFieldState()
    var selectedMemoId by remember { mutableStateOf<Long?>(null) }
    var searchResults by remember { mutableStateOf<List<MemoEntity>?>(null) }

    // 搜索防抖：300ms 后执行 LIKE 查询；空关键词回到全部笔记
    LaunchedEffect(searchState.text) {
        val kw = searchState.text.toString().trim()
        if (kw.isEmpty()) {
            searchResults = null
        } else {
            delay(300)
            searchResults = AppGraph.memoRepository.searchByContent(kw)
        }
    }

    // 详情覆盖层（M2：Markwon 渲染 + 编辑）
    selectedMemoId?.let { id ->
        Box(modifier = Modifier.fillMaxSize().background(c.bg)) {
            MemoDetailScreen(
                memoId = id,
                onClose = { selectedMemoId = null },
                onOpenMemo = { selectedMemoId = it },
            )
        }
        return
    }

    // 标签筛选（M3）：搜索优先，其次标签筛选，最后全部
    val isSearchMode = searchResults != null
    val baseList = searchResults ?: feed
    val displayList = remember(baseList, filterTag) {
        if (filterTag == null) baseList
        else baseList.filter { MemoParser.parseTags(it.content).contains(filterTag) }
    }

    fun saveCurrent() {
        val content = textState.text.toString().trim()
        if (content.isEmpty()) return
        scope.launch {
            AppGraph.memoRepository.create(content, System.currentTimeMillis())
            textState.clearText()
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Spacer(Modifier.height(12.dp))
        // 顶栏：菜单 + 标题
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Filled.Menu, contentDescription = "菜单", tint = c.textPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = when {
                    isSearchMode -> "搜索结果"
                    filterTag != null -> "#${filterTag}"
                    else -> "全部笔记"
                },
                style = t.screenTitle,
                color = c.textPrimary,
            )
        }
        // 标签筛选 chip（可一键清除）
        if (filterTag != null && !isSearchMode) {
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .background(color = c.accentSoft, shape = RoundedCornerShape(12.dp))
                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "#$filterTag", style = t.label, color = c.accent)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "×",
                        style = t.cardTitle,
                        color = c.accent,
                        modifier = Modifier.clickable { onClearFilter() },
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(text = "${displayList.size} 条", style = t.secondary, color = c.textTertiary)
            }
        }
        Spacer(Modifier.height(8.dp))

        // 常驻搜索框（圆角灰底）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .background(color = c.divider, shape = RoundedCornerShape(24.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, contentDescription = "搜索", tint = c.textTertiary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchState.text.isEmpty()) {
                    Text(text = "搜索笔记内容...", style = t.secondary, color = c.textTertiary)
                }
                BasicTextField(
                    state = searchState,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontFamily = t.body.fontFamily,
                        fontSize = t.body.fontSize,
                        color = c.textPrimary,
                    ),
                    cursorBrush = SolidColor(c.accent),
                )
            }
            if (searchState.text.isNotEmpty()) {
                Text(
                    text = "×",
                    style = t.cardTitle,
                    color = c.textTertiary,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clickable { searchState.clearText() },
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // 时间线（搜索态显示结果计数）
        LazyColumn(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isSearchMode) {
                item {
                    Text(
                        text = "找到 ${displayList.size} 条",
                        style = t.secondary,
                        color = c.textTertiary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
            if (displayList.isEmpty()) {
                item {
                    Spacer(Modifier.height(56.dp))
                    Text(
                        text = if (isSearchMode) "没有匹配的笔记" else "还没有笔记\n想到什么，随时记下来",
                        style = t.secondary,
                        color = c.textTertiary,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                items(displayList, key = { it.id }) { memo ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MemoCard(memo, onClick = { selectedMemoId = memo.id })
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }

        // 底部输入栏（对齐竞品：输入条常驻底部 + 工具行）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .background(color = c.surface)
                .border(width = 1.dp, color = c.cardBorder, shape = RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Box {
                if (textState.text.isEmpty()) {
                    Text(text = "🖊 任何想法...", style = t.body, color = c.textTertiary)
                }
                BasicTextField(
                    state = textState,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontFamily = t.body.fontFamily,
                        fontWeight = t.body.fontWeight,
                        fontSize = t.body.fontSize,
                        lineHeight = t.body.lineHeight,
                        color = c.textPrimary,
                    ),
                    cursorBrush = SolidColor(c.accent),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // # 标签快捷输入
                Text(
                    text = "#",
                    style = t.cardTitle,
                    color = c.accent,
                    modifier = Modifier.clickable { textState.edit { append("#") } },
                )
                Spacer(Modifier.width(16.dp))
                Text(text = "仅自己", style = t.secondary, color = c.textTertiary)
                Spacer(Modifier.weight(1f))
                val canSave = textState.text.trim().isNotEmpty()
                Icon(
                    imageVector = Icons.Filled.Send,
                    contentDescription = "保存",
                    tint = if (canSave) c.accent else c.textTertiary,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(enabled = canSave) { saveCurrent() },
                )
            }
        }
    }
    // focusRequester 保留给未来场景（当前底部输入栏常驻无需拉焦）
}

@Composable
private fun MemoCard(memo: MemoEntity, onClick: () -> Unit) {
    val c = LocalEasyColors.current
    val t = LocalEasyType.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val tags = MemoParser.parseTags(memo.content)
    // 正文剥离标签 token：标签由胶囊行单独呈现，不重复；再补表格块空行（随手记宽容化）
    val renderedBody = remember(memo.content) {
        MemoParser.normalizeForRender(MemoParser.stripTags(memo.content))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = c.surface, shape = RoundedCornerShape(14.dp))
            .border(width = 1.dp, color = c.cardBorder, shape = RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = TimeFormat.format(memo.createdAt), style = t.secondary, color = c.textTertiary)
            if (memo.pinned) {
                Spacer(Modifier.width(8.dp))
                Text(text = "置顶", style = t.label, color = c.accent)
            }
            Spacer(Modifier.weight(1f))
            Text(text = "⋯", style = t.secondary, color = c.textTertiary)
        }
        // 标签胶囊行：紧跟时间行（竞品同款，正文不再重复标签原文）
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEachIndexed { i, tag ->
                    val pair = c.tagPalette[i % c.tagPalette.size]
                    Box(
                        modifier = Modifier
                            .background(color = pair.first, shape = RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(text = "#$tag", style = t.label, color = pair.second)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // Markdown 渲染正文（剥离标签后；与详情同源同渲染）
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                TextView(ctx).apply {
                    typeface = ResourcesCompat.getFont(ctx, com.xiaojiaoyin.easynote.R.font.misans_regular)
                    setTextColor(android.graphics.Color.parseColor("#1F2329"))
                    textSize = 14f
                }
            },
            update = { tv ->
                AppGraph.markwon.setMarkdown(tv, renderedBody)
            },
        )
    }
}
