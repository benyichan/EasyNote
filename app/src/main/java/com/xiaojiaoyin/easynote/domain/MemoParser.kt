package com.xiaojiaoyin.easynote.domain

/**
 * 笔记内容解析纯函数（可 JVM 单测）：#标签、[[双链]]、字符数统计。
 * 口径集中在此文件，UI 与 Repository 均只消费这里。
 */
object MemoParser {

    private val TAG_REGEX = Regex("#([^#\\s，。！？；：、（）()【】\\[\\]{}\"'“”‘’]{1,32})")
    private val LINK_REGEX = Regex("\\[\\[([^\\[\\]]{1,64})]]")

    /** 解析 #标签，去重保序（不含 # 前缀） */
    fun parseTags(content: String): List<String> =
        TAG_REGEX.findAll(content).map { it.groupValues[1].trim() }.distinct().toList()

    /** 解析 [[双链目标名]]，去重保序 */
    fun parseLinkTargets(content: String): List<String> =
        LINK_REGEX.findAll(content).map { it.groupValues[1].trim() }.distinct().toList()

    /**
     * 宽松双链匹配：目标名与笔记首行比对——忽略大小写与首尾空格。
     * 优先精确命中；否则取「首行以目标名开头」的第一个候选（前缀匹配）。
     */
    fun matchLinkTarget(target: String, candidates: List<Pair<Long, String>>): Long? {
        val t = target.trim()
        if (t.isEmpty()) return null
        candidates.forEach { (id, firstLine) ->
            if (firstLine.trim().equals(t, ignoreCase = true)) return id
        }
        candidates.forEach { (id, firstLine) ->
            if (firstLine.trim().startsWith(t, ignoreCase = true)) return id
        }
        return null
    }

    /** 光标前缀以 [[ 结尾时，给出候选笔记列表（供自动补全浮层） */
    fun linkCandidatesBefore(input: String, candidates: List<Pair<Long, String>>): List<Pair<Long, String>> {
        val openIdx = input.lastIndexOf("[[")
        if (openIdx < 0) return emptyList()
        val afterOpen = input.substring(openIdx + 2)
        if (afterOpen.contains("]]")) return emptyList() // 已闭合，不弹补全
        val typed = afterOpen.trim().lowercase()
        if (typed.isEmpty()) return candidates.take(5)
        return candidates.filter { it.second.trim().lowercase().contains(typed) }.take(5)
    }

    /**
     * 移除正文中的 #标签 token（时间线卡片用：标签由胶囊行单独呈现，正文不再重复）。
     * 其余 Markdown 语法原样保留；移除后规整多余空白。
     */
    fun stripTags(content: String): String = content
        .replace(TAG_REGEX, "")
        .replace(Regex("[ \\t]{2,}"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    /** GFM 表格行：以 | 开头且含至少一个内部 |（如 |a|b| 或 |---|---|） */
    private val TABLE_ROW = Regex("^\\s*\\|.*\\|\\s*$")

    /**
     * 渲染前预处理：
     * 1) 双链 [[X]] → Markdown 链接（显示为链接样式，不再是裸方括号）
     * 2) GFM 表格必须前后有空行才解析为表格块，用户随手写常紧贴其他内容，自动补空行
     */
    fun normalizeForRender(content: String): String {
        // 双链转链接：URL 中的空格必须编码（否则 Markdown 在空格处截断，链接语法失效）
        val withLinks = LINK_REGEX.replace(content) { m ->
            val target = m.groupValues[1].trim()
            val encoded = target.replace(" ", "%20")
            "[$target](memo://$encoded)"
        }
        val lines = withLinks.lines()
        if (lines.isEmpty()) return content
        val out = mutableListOf<String>()
        var prevWasTable = false
        lines.forEachIndexed { idx, line ->
            val isTable = TABLE_ROW.matches(line)
            // 表格块起始：前一行不是表格且不是空行 → 补空行
            if (isTable && !prevWasTable && out.isNotEmpty() && out.last().isNotBlank()) {
                out.add("")
            }
            // 表格块结束：当前行不是表格而前一行是表格 → 先补空行
            if (!isTable && prevWasTable && line.isNotBlank()) {
                out.add("")
            }
            out.add(line)
            prevWasTable = isTable
            // 结尾处表格后补空行
            if (isTable && idx == lines.lastIndex) out.add("")
        }
        return out.joinToString("\n")
    }

    /**
     * 字符数口径：剥离 Markdown 标记（标题、强调、粗体、行内代码、链接、引用、列表、任务）
     * 后的纯文本长度，空白字符不计。
     */
    fun charCount(content: String): Int = stripMarkdown(content).count { !it.isWhitespace() }

    fun stripMarkdown(content: String): String = content
        .replace(Regex("```[\\s\\S]*?```"), " ")      // 围栏代码块
        .replace(Regex("`[^`]*`"), " ")               // 行内代码
        .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), " ") // 图片
        .replace(Regex("\\[([^\\]]*)]\\([^)]*\\)"), "$1") // 链接留文字
        .replace(LINK_REGEX, "$1")                     // 双链留目标名
        .replace(Regex("^\\s{0,3}#{1,6}\\s+", RegexOption.MULTILINE), "") // 标题
        .replace(Regex("^\\s{0,3}>\\s?", RegexOption.MULTILINE), "")      // 引用
        .replace(Regex("^\\s{0,3}([-*+]|\\d+\\.)\\s+", RegexOption.MULTILINE), "") // 列表
        .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")   // 粗体
        .replace(Regex("\\*([^*]+)\\*"), "$1")         // 斜体
        .replace(Regex("~~([^~]+)~~"), "$1")           // 删除线
        .replace(TAG_REGEX) { m -> m.groupValues[1] }  // 标签留名
}
