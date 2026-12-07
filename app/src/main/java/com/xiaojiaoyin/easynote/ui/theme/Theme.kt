package com.xiaojiaoyin.easynote.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.material3.darkColorScheme

/** 无涟漪指示器（小脚印系同款）：全局 clickable 不再出现灰色按压色块 */
private class NoIndicationNode : Modifier.Node()

private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = NoIndicationNode()
    override fun equals(other: Any?) = other === this
    override fun hashCode() = java.lang.System.identityHashCode(this)
}

/**
 * EasyNote 主题入口：EasyColors 走 CompositionLocal 分发，Material3 色板做最小桥接。
 * UI 层一律 LocalEasyColors.current 取色，M3 组件自动吃到 MiSans 字体。
 */
val LocalEasyColors = staticCompositionLocalOf { FlomoLight }
val LocalEasyType = staticCompositionLocalOf { easyType() }

@Composable
fun EasyTheme(
    kind: EasyThemeKind = EasyThemeKind.FLOMO_LIGHT,
    content: @Composable () -> Unit,
) {
    val colors = kind.colors()
    val type = easyType()
    val dark = kind == EasyThemeKind.FLOMO_DARK
    val m3Scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.bg,
            surface = colors.surface,
            outline = colors.cardBorder,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.bg,
            surface = colors.surface,
            outline = colors.cardBorder,
        )
    }
    CompositionLocalProvider(
        LocalIndication provides NoIndication, // 全局禁涟漪：flomo 风格无灰方块按压扩散
        LocalEasyColors provides colors,
        LocalEasyType provides type,
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = materialTypography(type),
            content = content,
        )
    }
}
