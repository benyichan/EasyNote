package com.xiaojiaoyin.easynote.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * EasyNote 主题 token：以 flomo 视觉为基准（白底极简卡片流 + 青碧主色 + 彩色标签胶囊），
 * 三套 palette token 级切换，所有 UI 只消费 EasyColors，禁止散落硬编码颜色。
 */
data class EasyColors(
    val bg: Color,            // 页面背景
    val surface: Color,       // 卡片底
    val cardBorder: Color,    // 卡片描边
    val textPrimary: Color,   // 主文字
    val textSecondary: Color, // 次级文字
    val textTertiary: Color,  // 弱化文字（时间戳等）
    val accent: Color,        // 主色（按钮/选中/链接）
    val accentSoft: Color,    // 主色浅底
    val onAccent: Color,      // 主色上的文字
    val inputBg: Color,       // 输入卡底
    val divider: Color,       // 分割线
    val heatEmpty: Color,     // 热力图空格（近底色，视觉安静）
    val heatLow: Color,       // 热力图低档
    val heatMid: Color,       // 热力图中档（高档=accent）
    // flomo 式彩色标签胶囊组（按标签名 hash 取色）
    val tagPalette: List<Pair<Color, Color>>, // (bg, text) 成对
)

/** A. flomo 亮：白底 + 青碧主色 */
val FlomoLight = EasyColors(
    bg = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE8EAEF),
    textPrimary = Color(0xFF1F2329),
    textSecondary = Color(0xFF51565F),
    textTertiary = Color(0xFF8A919F),
    accent = Color(0xFF26A69A),
    accentSoft = Color(0xFFE0F2F1),
    onAccent = Color(0xFFFFFFFF),
    inputBg = Color(0xFFFFFFFF),
    divider = Color(0xFFF0F1F4),
    heatEmpty = Color(0xFFF1F3F6),
    heatLow = Color(0xFFD9EEEA),
    heatMid = Color(0xFF8FD1C6),
    tagPalette = listOf(
        Color(0xFFE0F2F1) to Color(0xFF00796B), // teal
        Color(0xFFE3F2FD) to Color(0xFF1565C0), // blue
        Color(0xFFFFF3E0) to Color(0xFFE65100), // orange
        Color(0xFFF3E5F5) to Color(0xFF6A1B9A), // purple
        Color(0xFFFFEBEE) to Color(0xFFC62828), // red
        Color(0xFFE8F5E9) to Color(0xFF2E7D32), // green
    ),
)

/** B. flomo 暗：同布局深色版 */
val FlomoDark = EasyColors(
    bg = Color(0xFF141414),
    surface = Color(0xFF1E1E1E),
    cardBorder = Color(0xFF2C2C2C),
    textPrimary = Color(0xFFEAEAEA),
    textSecondary = Color(0xFFB0B0B0),
    textTertiary = Color(0xFF7A7A7A),
    accent = Color(0xFF2BBBAD),
    accentSoft = Color(0xFF103B37),
    onAccent = Color(0xFF0D1F1D),
    inputBg = Color(0xFF1E1E1E),
    divider = Color(0xFF262626),
    heatEmpty = Color(0xFF1C1C1C),
    heatLow = Color(0xFF1A3C38),
    heatMid = Color(0xFF2A7A6F),
    tagPalette = listOf(
        Color(0xFF1A3C38) to Color(0xFF7BD9CC),
        Color(0xFF16293F) to Color(0xFF8AB8F0),
        Color(0xFF3D2A12) to Color(0xFFF0B060),
        Color(0xFF2D1F3D) to Color(0xFFC9A0EE),
        Color(0xFF3D1A1A) to Color(0xFFEE8A8A),
        Color(0xFF173018) to Color(0xFF8FCE93),
    ),
)

/** C. 纸墨 flomo：米白纸底 + 墨黑 + 朱砂点缀（墨水屏气质变体） */
val PaperInk = EasyColors(
    bg = Color(0xFFFAF6EF),
    surface = Color(0xFFFFFDF8),
    cardBorder = Color(0xFFE8DFCE),
    textPrimary = Color(0xFF2B2620),
    textSecondary = Color(0xFF5C554A),
    textTertiary = Color(0xFF9C9080),
    accent = Color(0xFFB94A3A),
    accentSoft = Color(0xFFF9E8E4),
    onAccent = Color(0xFFFFFDF8),
    inputBg = Color(0xFFFFFDF8),
    divider = Color(0xFFF0E9DC),
    heatEmpty = Color(0xFFF3EDE0),
    heatLow = Color(0xFFE9E2CF),
    heatMid = Color(0xFFC9A96B),
    tagPalette = listOf(
        Color(0xFFF0E9DC) to Color(0xFF6B5D45), // 茶棕
        Color(0xFFE4EDE4) to Color(0xFF3E6B45), // 苔绿
        Color(0xFFF9E8E4) to Color(0xFFB94A3A), // 朱砂
        Color(0xFFE8EAF2) to Color(0xFF44507A), // 黛蓝
        Color(0xFFF2E7EE) to Color(0xFF7A4E71), // 紫檀
        Color(0xFFEDE6D6) to Color(0xFF8A7440), // 秋香
    ),
)

/** 主题枚举：token 级切换，设置页持久化 */
enum class EasyThemeKind(val label: String) {
    FLOMO_LIGHT("flomo 亮"),
    FLOMO_DARK("flomo 暗"),
    PAPER_INK("纸墨"),
}

fun EasyThemeKind.colors(): EasyColors = when (this) {
    EasyThemeKind.FLOMO_LIGHT -> FlomoLight
    EasyThemeKind.FLOMO_DARK -> FlomoDark
    EasyThemeKind.PAPER_INK -> PaperInk
}
