package com.xiaojiaoyin.easynote

import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.xiaojiaoyin.easynote.domain.MemoParser
import io.noties.markwon.Markwon
import io.noties.markwon.SoftBreakAddsNewLinePlugin
import io.noties.markwon.core.spans.BlockQuoteSpan
import io.noties.markwon.core.spans.BulletListItemSpan
import io.noties.markwon.core.spans.CodeSpan
import io.noties.markwon.core.spans.EmphasisSpan
import io.noties.markwon.core.spans.HeadingSpan
import io.noties.markwon.core.spans.StrongEmphasisSpan
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tables.TableSpan
import io.noties.markwon.ext.tasklist.TaskListPlugin
import io.noties.markwon.ext.tasklist.TaskListSpan
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Markdown 渲染矩阵回归（真机跑）：断言 Markwon 渲染产物的 span 类型与文本消费情况。
 * Markwon 4.6.2 使用自有 span 类（非标准 StyleSpan/BulletSpan），故按实际类名断言。
 * 目的：渲染回归自动暴露，不依赖人工截图。
 */
@RunWith(AndroidJUnit4::class)
class MarkdownRenderMatrixTest {

    private lateinit var markwon: Markwon
    private lateinit var tv: TextView

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        // 与生产 AppGraph 完全同配置（含 SoftBreakAddsNewLine，保证软换行口径一致）
        markwon = Markwon.builder(ctx)
            .usePlugin(SoftBreakAddsNewLinePlugin.create())
            .usePlugin(TablePlugin.create(ctx))
            .usePlugin(TaskListPlugin.create(ctx))
            .usePlugin(StrikethroughPlugin.create())
            .build()
        tv = TextView(ctx)
    }

    /** 完整渲染链路：normalizeForRender → parse → render（与线上 setMarkdown 内部一致） */
    private fun render(markdown: String): Spanned =
        markwon.render(markwon.parse(MemoParser.normalizeForRender(markdown)))

    private inline fun <reified T> Spanned.hasSpan(): Boolean =
        getSpans(0, length, T::class.java).isNotEmpty()

    @Test
    fun headings_渲染为标题span() {
        val s = render("# 标题一")
        assertTrue("应存在 HeadingSpan，实际文本：$s", s.hasSpan<HeadingSpan>())
        assertTrue("标题语法标记应被消费", !s.toString().contains("# "))
    }

    @Test
    fun bold_渲染为加粗span() {
        val s = render("这是**加粗**文字")
        assertTrue("应存在 StrongEmphasisSpan，实际文本：$s", s.hasSpan<StrongEmphasisSpan>())
        assertTrue("加粗标记应被消费", !s.toString().contains("**"))
    }

    @Test
    fun italic_渲染为斜体span() {
        val s = render("这是*斜体*文字")
        assertTrue("应存在 EmphasisSpan，实际文本：$s", s.hasSpan<EmphasisSpan>())
        assertTrue("斜体标记应被消费", !s.toString().contains("*斜体*"))
    }

    @Test
    fun strikethrough_渲染为删除线span() {
        val s = render("这是~~删除~~文字")
        assertTrue("应存在 StrikethroughSpan，实际文本：$s", s.hasSpan<StrikethroughSpan>())
        assertTrue("删除线标记应被消费", !s.toString().contains("~~"))
    }

    @Test
    fun inlineCode_渲染为行内代码span() {
        val s = render("执行 `pendingTask()` 方法")
        assertTrue("应存在 CodeSpan，实际文本：$s", s.hasSpan<CodeSpan>())
        assertTrue("反引号应被消费", !s.toString().contains("`"))
    }

    @Test
    fun softBreak_单回车渲染为真换行() {
        val s = render("第一行\n第二行").toString()
        assertTrue("单回车应保留为换行，实际：$s", s.contains("第一行\n第二行"))
    }

    @Test
    fun bulletList_渲染为列表项span() {
        val s = render("- 第一项\n- 第二项")
        assertTrue("应存在 BulletListItemSpan，实际文本：$s", s.hasSpan<BulletListItemSpan>())
    }

    @Test
    fun taskList_渲染为任务复选框span() {
        val s = render("- [ ] 未完成\n- [x] 已完成")
        assertTrue("应存在 TaskListSpan，实际文本：$s", s.hasSpan<TaskListSpan>())
        assertTrue("复选框标记应被消费", !s.toString().contains("[ ]"))
    }

    @Test
    fun blockQuote_渲染为引用块span() {
        val s = render("> 被引用的话")
        assertTrue("应存在 BlockQuoteSpan，实际文本：$s", s.hasSpan<BlockQuoteSpan>())
        assertTrue("引用标记应被消费", !s.toString().contains("> "))
    }

    @Test
    fun table_紧贴上文的表格也能识别() {
        // 用户随手写：表格前不空行（normalizeForRender 负责补空行）
        val s = render("结论如下\n|列1|列2|\n|-|-|\n|甲|乙|")
        assertTrue("应存在 TableSpan（表格被识别），实际文本：$s", s.hasSpan<TableSpan>())
    }

    @Test
    fun tagStripped_标签不进正文() {
        val body = MemoParser.stripTags("开会 #工作 明早九点")
        val s = render(body).toString()
        assertTrue("正文不含 #工作", !s.contains("#工作"))
        assertTrue("正文保留其余内容", s.contains("开会") && s.contains("明早九点"))
    }

    @Test
    fun mixedDocument_多语法混排不互相破坏() {
        val md = "# 标题\n正文有**粗体**和~~删除~~\n- [x] 完成项\n> 引用\n\n|k|v|\n|-|-|\n|a|b|\n\n结尾"
        val s = render(md)
        assertTrue("标题 span", s.hasSpan<HeadingSpan>())
        assertTrue("粗体 span", s.hasSpan<StrongEmphasisSpan>())
        assertTrue("删除线 span", s.hasSpan<StrikethroughSpan>())
        assertTrue("任务 span", s.hasSpan<TaskListSpan>())
        assertTrue("引用 span", s.hasSpan<BlockQuoteSpan>())
        assertTrue("表格 span", s.hasSpan<TableSpan>())
        assertTrue("尾部正文保留", s.toString().contains("结尾"))
    }
}
