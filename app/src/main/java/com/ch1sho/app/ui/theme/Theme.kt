package com.ch1sho.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

/**
 * 系統的「移除動畫」（開發者選項或無障礙裡的動畫時長縮放＝0）。和小程式的 prefers-reduced-motion 一樣：
 * 開了就不播裝飾性的動畫（計時環的呼吸、環變勾、星球、水母牙齒、水面），只留必要的切換。
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * 齿守的主題：M3 Expressive（MaterialExpressiveTheme＋MotionScheme.expressive()）。
 * - 顏色：固定的種子色產生的色票（Schemes.kt）。沒有用 Android 12 的動態取色：動態取色會蓋掉主題色「今天完成幾輪」的意義（docs/DEVELOPMENT.md 待確認）。
 * - 換色（例如刷完一輪）用 motionScheme 的 slow effects 過渡，和小程式的背景色過渡一樣慢慢換。
 * - 形狀：MD3 預設 Shapes；卡片和面板的圓角跟著元件的預設值。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Ch1ShoTheme(scheme: ColorScheme, content: @Composable () -> Unit) {
    val reduced = rememberReducedMotion()
    val motion = remember { MotionScheme.expressive() }
    var from by remember { mutableStateOf(scheme) }
    var to by remember { mutableStateOf(scheme) }
    val t = remember { Animatable(1f) }
    LaunchedEffect(scheme) {
        if (scheme == to) return@LaunchedEffect
        from = lerpScheme(from, to, t.value)
        to = scheme
        if (reduced) {
            t.snapTo(1f)
        } else {
            t.snapTo(0f)
            t.animateTo(1f, motion.slowEffectsSpec())
        }
    }
    val current = if (t.value >= 1f) to else lerpScheme(from, to, t.value)
    CompositionLocalProvider(LocalReducedMotion provides reduced) {
        MaterialExpressiveTheme(
            colorScheme = current,
            motionScheme = motion,
            typography = TkTypography,
            shapes = Shapes(),
            content = content,
        )
    }
}

/** 兩套色票之間的過渡（每個顏色角色各自插值）。 */
fun lerpScheme(a: ColorScheme, b: ColorScheme, t: Float): ColorScheme {
    if (t <= 0f) return a
    if (t >= 1f) return b
    return b.copy(
        primary = lerp(a.primary, b.primary, t),
        onPrimary = lerp(a.onPrimary, b.onPrimary, t),
        primaryContainer = lerp(a.primaryContainer, b.primaryContainer, t),
        onPrimaryContainer = lerp(a.onPrimaryContainer, b.onPrimaryContainer, t),
        inversePrimary = lerp(a.inversePrimary, b.inversePrimary, t),
        secondary = lerp(a.secondary, b.secondary, t),
        onSecondary = lerp(a.onSecondary, b.onSecondary, t),
        secondaryContainer = lerp(a.secondaryContainer, b.secondaryContainer, t),
        onSecondaryContainer = lerp(a.onSecondaryContainer, b.onSecondaryContainer, t),
        tertiary = lerp(a.tertiary, b.tertiary, t),
        onTertiary = lerp(a.onTertiary, b.onTertiary, t),
        tertiaryContainer = lerp(a.tertiaryContainer, b.tertiaryContainer, t),
        onTertiaryContainer = lerp(a.onTertiaryContainer, b.onTertiaryContainer, t),
        background = lerp(a.background, b.background, t),
        onBackground = lerp(a.onBackground, b.onBackground, t),
        surface = lerp(a.surface, b.surface, t),
        onSurface = lerp(a.onSurface, b.onSurface, t),
        surfaceVariant = lerp(a.surfaceVariant, b.surfaceVariant, t),
        onSurfaceVariant = lerp(a.onSurfaceVariant, b.onSurfaceVariant, t),
        surfaceTint = lerp(a.surfaceTint, b.surfaceTint, t),
        inverseSurface = lerp(a.inverseSurface, b.inverseSurface, t),
        inverseOnSurface = lerp(a.inverseOnSurface, b.inverseOnSurface, t),
        outline = lerp(a.outline, b.outline, t),
        outlineVariant = lerp(a.outlineVariant, b.outlineVariant, t),
        surfaceBright = lerp(a.surfaceBright, b.surfaceBright, t),
        surfaceContainer = lerp(a.surfaceContainer, b.surfaceContainer, t),
        surfaceContainerHigh = lerp(a.surfaceContainerHigh, b.surfaceContainerHigh, t),
        surfaceContainerHighest = lerp(a.surfaceContainerHighest, b.surfaceContainerHighest, t),
        surfaceContainerLow = lerp(a.surfaceContainerLow, b.surfaceContainerLow, t),
        surfaceContainerLowest = lerp(a.surfaceContainerLowest, b.surfaceContainerLowest, t),
        surfaceDim = lerp(a.surfaceDim, b.surfaceDim, t),
    )
}
