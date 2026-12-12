package com.ch1sho.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ch1sho.app.R
import com.ch1sho.app.data.T
import com.ch1sho.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

/** 全 App 共用一個 snackbar（MD3 Snackbar；首頁的「撤销」也在這裡）。 */
val LocalSnackbar = staticCompositionLocalOf { SnackbarHostState() }

/**
 * 「現在」：畫面在前景時每 15 秒更新一次，回到前景時立刻更新。
 * 用來判斷現在是哪個時段、一天換了沒有（一天從起床前兩小時開始）。
 */
@Composable
fun rememberNow(): State<Long> {
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now.longValue = System.currentTimeMillis()
                delay(15_000)
            }
        }
    }
    return now
}

/** Material Symbols Rounded（res/drawable/ms_*.xml，tools/gen_symbols.py 下載的 Android XML） */
@Composable
fun Sym(@DrawableRes id: Int, modifier: Modifier = Modifier, contentDescription: String? = null, tint: Color = LocalContentColor.current) {
    Icon(painterResource(id), contentDescription, modifier, tint)
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

/** 12月12日 */
@Composable
fun monthDay(key: String): String {
    val d = T.keyToDate(key)
    return stringResource(R.string.month_day, d.monthValue, d.dayOfMonth)
}

/** 12月12日 周六 */
@Composable
fun dateWithWeekday(key: String): String =
    stringResource(R.string.date_with_weekday, monthDay(key), stringResource(R.string.weekday_chars)[T.weekday(key)].toString())

/**
 * 背景的水波（小程式 components/water-bg）：一週的進度只在這裡呈現（一個資訊只呈現一次）。
 * - 顏色：水 surface-container-high、後層波 surface-container-highest；全滿時整個背景都是水。
 * - 水位從導航列上緣（[base]）往上升：高度＝base＋（螢幕高－base－6dp）× 水位。
 * - 水面：振幅 3dp、波長 40dp（沿用 M3 線性波浪進度的 token）；前層每秒移動一個波長、後層 0.6 倍、錯開半個波長。
 *   只有「今天」讓水面動（[animated]）；系統移除動畫時不動。水位變化用 motionScheme 的 slow spatial。
 */
@Composable
fun WaterBackground(level: Float, full: Boolean, animated: Boolean, base: Dp, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val cs = MaterialTheme.colorScheme
    val lv by animateFloatAsState(
        targetValue = if (full) 1f else level.coerceIn(0f, 1f),
        animationSpec = if (reduced) snap() else MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "water",
    )
    val moving = animated && !reduced
    val inf = rememberInfiniteTransition(label = "wave")
    val front by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart), label = "front")
    val back by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1667, easing = LinearEasing), RepeatMode.Restart), label = "back")
    Canvas(modifier.fillMaxSize()) {
        drawRect(if (full) cs.surfaceContainerHigh else cs.surface)
        if (full || lv <= 0.001f) return@Canvas
        val wl = 40.dp.toPx()
        val a = 3.dp.toPx()
        val b = base.toPx()
        val top = size.height - (b + (size.height - b - 6.dp.toPx()) * lv)
        fun crest(shift: Float, color: Color) {
            val p = Path()
            val y0 = top - 6.dp.toPx()
            val steps = ceil(size.width / 2f).toInt() + 1
            for (i in 0..steps) {
                val x = i * 2f
                val y = y0 + a - a * sin(2 * PI * (x - shift) / wl).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.lineTo(size.width, size.height)
            p.lineTo(0f, size.height)
            p.close()
            drawPath(p, color)
        }
        crest((if (moving) back else 0f) * wl - wl / 2f, cs.surfaceContainerHighest)
        crest((if (moving) front else 0f) * wl, cs.surfaceContainerHigh)
    }
}

/** 水面離畫面頂端多遠（px，和 [WaterBackground] 同一個算法；日曆的水母牙齒用它找水面）。沒有水＝null，全滿＝0 */
fun waterTopPx(level: Float, full: Boolean, height: Float, basePx: Float, density: Float): Float? {
    if (full) return 0f
    if (level <= 0f) return null
    return height - (basePx + (height - basePx - 6 * density) * level.coerceAtMost(1f)) - 3 * density
}
