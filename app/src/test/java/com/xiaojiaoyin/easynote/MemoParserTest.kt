package com.xiaojiaoyin.easynote

import com.xiaojiaoyin.easynote.domain.MemoParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** MemoParser 纯函数单测：#标签、[[双链]]、字符数口径（墨待系 JVM 裸测试范式） */
class MemoParserTest {

    @Test
    fun `单个标签正常解析`() {
        assertEquals(listOf("产品"), MemoParser.parseTags("今天上线了 #产品 很开心"))
    }

    @Test
    fun `多个标签去重保序`() {
        assertEquals(listOf("产品", "记录"), MemoParser.parseTags("#产品 写一下 #记录 再说一遍 #产品"))
    }

    @Test
    fun `中文标点后的标签不误吞`() {
        assertEquals(listOf("标签"), MemoParser.parseTags("这是一句话，#标签 结尾。"))
    }

    @Test
    fun `无标签返回空`() {
        assertEquals(emptyList<String>(), MemoParser.parseTags("没有标签的普通内容 # 也不算"))
    }

    @Test
    fun `双链解析去重`() {
        assertEquals(listOf("项目总览", "周报"), MemoParser.parseLinkTargets("见 [[项目总览]] 与 [[周报]]，重复 [[项目总览]]"))
    }

    @Test
    fun `普通方括号不误判为双链`() {
        assertEquals(emptyList<String>(), MemoParser.parseLinkTargets("数组 [0] 和 [1] 不是链接"))
    }

    @Test
    fun `字符数剥离markdown标记`() {
        // 标题#、粗体**、列表-、代码`、空白均不计
        val md = "# 标题\n**粗体内容**\n- 列表项\n`code x`"
        val expected = "标题粗体内容列表项".length
        assertEquals(expected, MemoParser.charCount(md))
    }

    @Test
    fun `空内容字符数为零`() {
        assertEquals(0, MemoParser.charCount(""))
    }

    @Test
    fun `stripTags 移除标签保留其余内容`() {
        assertEquals("开会 明早九点", MemoParser.stripTags("开会 #工作 明早九点"))
    }

    @Test
    fun `stripTags 保留markdown语法`() {
        assertEquals("**粗体** 写完", MemoParser.stripTags("**粗体** #记录 写完"))
    }

    @Test
    fun `stripTags 全标签时结果为空`() {
        assertEquals("", MemoParser.stripTags("#标签一 #标签二"))
    }

    @Test
    fun `normalizeForRender 表格紧贴上文时补空行`() {
        val input = "结论如下\n|a|b|\n|-|-|\n|1|2|"
        val out = MemoParser.normalizeForRender(input)
        assertTrue("表格前应有空行", out.contains("结论如下\n\n|a|b|"))
        assertTrue("表格后应补空行", out.endsWith("|1|2|\n"))
    }

    @Test
    fun `normalizeForRender 表格后紧贴正文时补空行`() {
        val input = "|a|b|\n|-|-|\n|1|2|\n后续说明"
        val out = MemoParser.normalizeForRender(input)
        assertTrue("表格块后应补空行", out.contains("|1|2|\n\n后续说明"))
    }

    @Test
    fun `normalizeForRender 双链转为链接且编码空格`() {
        val out = MemoParser.normalizeForRender("见 [[Project Overview]] 详情")
        assertEquals("见 [Project Overview](memo://Project%20Overview) 详情", out)
    }

    @Test
    fun `normalizeForRender 链接URL不含未编码空格`() {
        val out = MemoParser.normalizeForRender("[[My Note]]")
        assertTrue("URL 不应含空格：$out", !out.substringAfter("](").substringBefore(")").contains(" "))
    }

    @Test
    fun `normalizeForRender 非表格内容不改变`() {
        val input = "第一行\n第二行\n- 列表"
        assertEquals(input, MemoParser.normalizeForRender(input))
    }

    @Test
    fun `normalizeForRender 已有空行的表格保持稳定`() {
        val input = "上文\n\n|a|b|\n|-|-|\n\n下文"
        assertEquals(input, MemoParser.normalizeForRender(input))
    }
}
