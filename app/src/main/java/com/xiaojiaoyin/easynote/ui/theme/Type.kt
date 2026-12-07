package com.xiaojiaoyin.easynote.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.xiaojiaoyin.easynote.R

/**
 * 全局字体：MiSans（中英文/数字统一，免费商用授权）+ JetBrains Mono（代码块等宽，OFL）。
 * 字阶五级，禁止散落硬编码 fontSize（小脚印系约定）。
 */
val MiSans = FontFamily(
    Font(R.font.misans_regular, FontWeight.Normal),
    Font(R.font.misans_medium, FontWeight.Medium),
    Font(R.font.misans_bold, FontWeight.Bold),
)

val MonoFont = FontFamily(
    Font(R.font.jbmono_regular, FontWeight.Normal),
)

data class EasyType(
    val screenTitle: TextStyle,  // 屏题
    val cardTitle: TextStyle,    // 卡题
    val body: TextStyle,         // 正文
    val secondary: TextStyle,    // 辅助
    val label: TextStyle,        // 标签/胶囊
    val mono: TextStyle,         // 代码块等宽
)

fun easyType(): EasyType = EasyType(
    screenTitle = TextStyle(fontFamily = MiSans, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    cardTitle = TextStyle(fontFamily = MiSans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    body = TextStyle(fontFamily = MiSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    secondary = TextStyle(fontFamily = MiSans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    label = TextStyle(fontFamily = MiSans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
    mono = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
)

/** Material3 Typography 桥接（M3 组件默认吃这份，保证全局字体统一为 MiSans） */
fun materialTypography(type: EasyType): Typography = Typography(
    headlineSmall = type.screenTitle,
    titleMedium = type.cardTitle,
    bodyLarge = type.body,
    bodyMedium = type.secondary,
    labelSmall = type.label,
)
