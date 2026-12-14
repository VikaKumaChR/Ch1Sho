package com.ch1sho.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ch1sho.app.ui.Sketch.TAU
import com.ch1sho.app.ui.Sketch.pt
import com.ch1sho.app.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * 日曆下方的牙齒星球（小程式 utils/planet.js、utils/jelly.js、components/tooth-planet），用 Compose Canvas＋逐幀時鐘重做。
 * - 素描：星球輪廓分三筆，每筆兩頭畫過頭、交接處交叉，再疊一層更淡更細、錯開 2px 的「第二遍」；環和衛星各一筆。
 * - 筆壓：依筆速重新取點，再交給 perfect-freehand 模擬筆壓（快的地方細、轉彎處粗；最細不小於 1.5px）。
 * - 線條顫動：預先畫好 3 張，每秒 12 張輪流換；手畫的不平只在小尺度（每 4 個點一個起伏、約 0.6px）。
 * - 運動只做剛體：星球和環一起上下浮動 3px（sine ease-in-out），不縮放；衛星 8 秒一圈，每半圈一段 back 緩動（慢起、加速、慢停、微微衝過頭）。
 * - 水位不到一半：水裡只有三顆像水母一樣游的牙齒。到一半（或全滿）：換成星球和衛星，游泳的牙齒不在了
 *   （小程式第九輪 2026-12-13 的修正）。換的時候兩種不同時出現：離開的先淡出 0.3 秒，進來的再淡入 0.9 秒；星球淡入時從下面浮上來 14dp。
 * - 頁面不在前景（或面板打開、[running] 為 false）時暫停；系統移除動畫時只畫一張靜止的畫面。
 * 尺寸以 dp 計算（＝小程式的 CSS px），畫的時候整個乘上螢幕密度。
 */
private const val CYCLE = 8f
private const val BOIL_FPS = 12f
private const val TAKES = 3
private const val ROUGH = 0.6f
private const val FLOAT = 3f
private const val GHOST_SHIFT = 2f
private const val SAT_SIZE = 0.19f
private const val SHOW_AT = 0.5f
private const val OUT_MS = 300 // 換畫面：原來的先淡出……
private const val IN_MS = 900 // ……淡完了，新的才淡入
private const val RISE = 14f
private const val STILL_AT = 2f

/** 臼齒輪廓的控制點（單位座標：中心 0,0，高約 2；從左上牙尖開始，順時針） */
private val TOOTH = listOf(
    pt(-0.5f, -0.95f), pt(-0.22f, -0.9f), pt(0f, -0.74f), pt(0.22f, -0.9f), pt(0.5f, -0.95f),
    pt(0.8f, -0.75f), pt(0.9f, -0.4f), pt(0.78f, 0f),
    pt(0.68f, 0.4f), pt(0.58f, 0.85f), pt(0.42f, 0.95f), pt(0.28f, 0.7f), pt(0.14f, 0.32f),
    pt(0f, 0.22f),
    pt(-0.14f, 0.32f), pt(-0.28f, 0.7f), pt(-0.42f, 0.95f), pt(-0.58f, 0.85f), pt(-0.68f, 0.4f),
    pt(-0.78f, 0f), pt(-0.9f, -0.4f), pt(-0.8f, -0.75f),
)
private val STROKES = listOf(floatArrayOf(-0.04f, 0.4f), floatArrayOf(0.36f, 0.72f), floatArrayOf(0.68f, 0.985f))
private val SHINE = listOf(pt(-0.56f, -0.5f), pt(-0.5f, -0.66f), pt(-0.36f, -0.74f))

private fun stroke(points: List<P2>, size: Float) = Freehand.path(Freehand.outline(points, Freehand.Opts(size = size)))

private class Take(val main: List<Path>, val ghost: List<Path>, val shine: Path, val ringBack: Path, val ringFront: Path, val sat: Path)

private class Scene(val w: Float, val h: Float) {
    val r = max(18f, min(h * 0.3f, w * 0.16f)) // 星球（大牙齒）半高
    val cx = w / 2
    val cy = h / 2
    val rx = r * 1.9f
    val ry = r * 0.48f
    val tilt = -0.2f
    private val loop = Sketch.catmull(TOOTH, 10, true)
    val body: Path = Path().apply {
        Sketch.scale(loop, r).forEachIndexed { i, q -> if (i == 0) moveTo(q[0], q[1]) else lineTo(q[0], q[1]) }
        close()
    }
    private val sr = r * SAT_SIZE
    private val strokes = STROKES.map { Sketch.penPath(Sketch.overshoot(Sketch.scale(Sketch.openPart(loop, it[0], it[1]), r), r * 0.1f), 90, 0.75f) }
    private val shine = Sketch.penPath(Sketch.scale(Sketch.catmull(SHINE, 8, false), r), 24, 0.4f)
    private val ringBack = Sketch.penPath(Sketch.overshoot(Sketch.ellipseArc(rx, ry, PI.toFloat() + 0.16f, TAU - 0.16f, 48), r * 0.06f), 70, 0.5f)
    private val ringFront = Sketch.penPath(Sketch.overshoot(Sketch.ellipseArc(rx, ry, 0.16f, PI.toFloat() - 0.16f, 48), r * 0.06f), 70, 0.5f)
    private val sat = Sketch.penPath(Sketch.overshoot(Sketch.scale(Sketch.openPart(loop, 0.03f, 1.01f), sr), sr * 0.12f), 70, 0.6f)
    val takes = (0 until TAKES).map { t ->
        Take(
            main = strokes.mapIndexed { i, s -> stroke(Sketch.rough(s, 11f + t * 7 + i, ROUGH), 2.8f) },
            ghost = strokes.mapIndexed { i, s -> stroke(Sketch.rough(s, 101f + t * 7 + i, ROUGH * 1.8f, GHOST_SHIFT), 1.6f) },
            shine = stroke(Sketch.rough(shine, 201f + t, ROUGH * 0.6f), 2f),
            ringBack = stroke(Sketch.rough(ringBack, 301f + t, ROUGH), 1.8f),
            ringFront = stroke(Sketch.rough(ringFront, 401f + t, ROUGH), 2f),
            sat = stroke(Sketch.rough(sat, 501f + t, ROUGH * 0.6f), 1.7f),
        )
    }
}

/** 衛星在環上的角度：每半圈（4 秒）一段 back 緩動 */
private fun satAngle(t: Float): Float {
    val x = t / (CYCLE / 2)
    val half = floor(x)
    return PI.toFloat() * (half + Sketch.back(x - half)) + 0.6f
}

private fun DrawScope.drawPlanet(sc: Scene, t: Float, color: Color, alpha: Float, dy: Float) {
    val take = sc.takes[((floor(t * BOIL_FPS).toInt() % TAKES) + TAKES) % TAKES]
    val u = Sketch.frac(t / CYCLE)
    val bob = -FLOAT * (0.5f - 0.5f * cos(TAU * u))
    val a = satAngle(t)
    val front = sin(a) >= 0
    val depth = (sin(a) + 1) / 2
    val spin = -0.3f + 0.35f * sin(TAU * u)
    val cy = sc.cy + bob + dy
    val ex = sc.rx * cos(a)
    val ey = sc.ry * sin(a)
    val sx = sc.cx + ex * cos(sc.tilt) - ey * sin(sc.tilt)
    val sy = cy + ex * sin(sc.tilt) + ey * cos(sc.tilt)
    val deg = (180f / PI).toFloat()
    fun drawSat() {
        // 透視：繞到後面遠一點、淡一點、小一點（連續變化，前後交換的時候不會跳）
        val k = 0.85f + 0.15f * depth
        translate(sx, sy) {
            rotate(spin * deg, Offset.Zero) {
                scale(k, k, Offset.Zero) { drawPath(take.sat, color, alpha = (0.35f + 0.65f * depth) * alpha) }
            }
        }
    }
    // 環的後半圈 → 後面的衛星 → 挖空星球裡面 → 星球 → 環的前半圈 → 前面的衛星
    translate(sc.cx, cy) { rotate(sc.tilt * deg, Offset.Zero) { drawPath(take.ringBack, color, alpha = 0.45f * alpha) } }
    if (!front) drawSat()
    translate(sc.cx, cy) {
        drawPath(sc.body, Color.Black, alpha = alpha, blendMode = BlendMode.DstOut)
        take.ghost.forEach { drawPath(it, color, alpha = 0.35f * alpha) }
        take.main.forEach { drawPath(it, color, alpha = alpha) }
        drawPath(take.shine, color, alpha = 0.7f * alpha)
    }
    translate(sc.cx, cy) { rotate(sc.tilt * deg, Offset.Zero) { drawPath(take.ringFront, color, alpha = 0.75f * alpha) } }
    if (front) drawSat()
}

// ---------- 水母牙齒（三顆；牙冠是傘，兩條牙根是划水的觸手） ----------
private const val PULSE = 1.6f
private const val POWER = 0.24f
private const val LAG = 0.07f
private const val WANDER_X = 27f
private const val SIZE = 0.42f
private const val MIN_SIZE = 18f
private const val MAX_SIZE = 30f
private const val JELLY_STILL_AT = 1.2f
private const val OPEN = -0.34f
private const val CLOSE = 0.1f
private val PIVOT = pt(0.45f, 0.2f)
private val RIGHT_ROOT = setOf(8, 9, 10, 11, 12)
private val LEFT_ROOT = setOf(14, 15, 16, 17, 18)
private const val THIRD = (2 * PI / 3).toFloat()
private const val DEEP = 3f
private const val BOB = 0.15f

private class Swimmer(val k: Float, val pulse: Float, val wx: Float, val wy: Float, val off: Float, val px: Float, val py: Float, val lane: Float, val shallow: Float, val alpha: Float)

private val SWIMMERS = listOf(
    Swimmer(1f, PULSE, WANDER_X, 11f, 0f, 0f, 1.3f, 0.5f, 0.5f, 0.9f),
    Swimmer(0.82f, 1.9f, WANDER_X, 13f, 0.43f, THIRD, 0.2f, 1f / 6, 0f, 0.78f),
    Swimmer(0.68f, 1.35f, WANDER_X, 9f, 0.71f, 2 * THIRD, 2.4f, 5f / 6, 1f, 0.66f),
)

private fun contraction(phase: Float): Float {
    val x = Sketch.frac(phase)
    if (x < POWER) return Sketch.sine(x / POWER)
    return (1 - (x - POWER) / (1 - POWER)).pow(2.4f)
}

private fun rootAngle(c: Float) = OPEN + (CLOSE - OPEN) * c

private fun jellyShape(phase: Float): List<P2> {
    val c = contraction(phase)
    val base = rootAngle(c)
    val whip = (rootAngle(contraction(phase - LAG)) - base) * 0.9f
    val sx = 1 - 0.12f * c
    val sy = 1 + 0.08f * c
    val stretch = 1 + 0.1f * c
    return TOOTH.mapIndexed { i, q ->
        val side = if (i in RIGHT_ROOT) 1 else if (i in LEFT_ROOT) -1 else 0
        if (side == 0) return@mapIndexed pt(q[0] * sx, if (q[1] < 0) q[1] * sy else q[1])
        val px = PIVOT[0] * side
        val py = PIVOT[1]
        val dx = q[0] - px
        val dy = q[1] - py
        val reach = min(1f, hypot(dx, dy) / 0.8f)
        val a = side * (base + whip * reach)
        pt(px + (dx * cos(a) - dy * sin(a)) * stretch, py + (dx * sin(a) + dy * cos(a)) * stretch)
    }
}

private fun surge(t: Float, pulse: Float): Float {
    val n = floor(t / pulse)
    val x = t / pulse - n
    return (n + 1 - (1 - x).pow(3)) * pulse
}

private class Band(val size: Float, val left: Float, val right: Float, val top: Float, val bottom: Float)

/** 能游的範圍（最大那顆的中心點）。surface：水面在 canvas 裡的 y；沒有水或放不下＝null */
private fun region(w: Float, h: Float, sc: Scene, surface: Float?): Band? {
    if (surface == null) return null
    val size = (sc.r * SIZE).coerceIn(MIN_SIZE, MAX_SIZE)
    val half = size / 2
    val top = max(surface + half + 4, half + 4)
    val bottom = h - half * 1.15f - 2
    val left = half + 8
    val right = w - half - 8
    if (bottom < top || right <= left) return null
    return Band(size, left, right, top, bottom)
}

private fun lanes(a: Band?): List<Band>? {
    a ?: return null
    val hh = a.bottom - a.top
    val deep = hh >= a.size * DEEP
    val pair = a.size * (SWIMMERS[0].k + SWIMMERS[1].k) / 2
    return SWIMMERS.map { sw ->
        val size = a.size * sw.k
        val c = a.top + (if (deep) sw.lane else sw.shallow) * hh
        val half = if (deep) max(size * BOB, (hh / 3 - pair) / 2) else size * BOB
        Band(size, a.left, a.right, max(a.top, c - half), min(a.bottom, c + half))
    }
}

private fun DrawScope.drawJelly(bands: List<Band>?, t: Float, color: Color, alpha: Float) {
    bands ?: return
    for (i in 2 downTo 0) { // 遠的（小的）先畫，近的蓋在上面
        val sw = SWIMMERS[i]
        val b = bands[i]
        val tt = t + sw.off * sw.pulse
        val s = surge(tt, sw.pulse)
        val phase = tt / sw.pulse
        val mx = (b.left + b.right) / 2
        val ax = (b.right - b.left) / 2
        val my = (b.top + b.bottom) / 2
        val ay = (b.bottom - b.top) / 2
        val hopMax = min(ay, b.size * 0.12f)
        val x0 = Sketch.frac(phase)
        val hop = if (x0 < 0.55f) hopMax * sin(PI.toFloat() * x0 / 0.55f) else 0f
        val dir = cos(TAU * s / sw.wx + sw.px)
        val x = mx + ax * sin(TAU * s / sw.wx + sw.px)
        val y = my + (ay - hopMax) * sin(TAU * s / sw.wy + sw.py) - hop + hopMax / 2
        val tilt = 0.32f * dir + 0.05f * sin(TAU * phase)
        val k = b.size / 1.9f
        val loop = Sketch.catmull(Sketch.scale(jellyShape(phase), k), 10, true)
        val path = Sketch.penPath(Sketch.overshoot(Sketch.openPart(loop, 0.03f, 1.01f), b.size * 0.06f), 70, 0.6f)
        val seed = 601f + i * 31 + (floor(t * BOIL_FPS).toInt() % TAKES) * 7
        val outline = Freehand.path(Freehand.outline(Sketch.rough(path, seed, ROUGH * 0.6f), Freehand.Opts(size = 1.7f)))
        translate(x, y) { rotate(tilt * 180f / PI.toFloat(), Offset.Zero) { drawPath(outline, color, alpha = sw.alpha * alpha) } }
    }
}

/**
 * @param water 這一週的水位（和背景水波同一個值）；[waterTop] 水面在這個 canvas 裡的 y（px，null＝沒有水；在 canvas 上面＝負的）
 * @param running false＝暫停（例如日曆的詳情面板打開）
 */
@Composable
fun ToothPlanet(modifier: Modifier, color: Color, water: Float, full: Boolean, waterTop: Float?, running: Boolean) {
    val reduced = LocalReducedMotion.current
    val wanted = full || water >= SHOW_AT - 1e-6f
    // 星球和游泳的牙齒各自的透明度，同一時間最多一個不是 0。元件剛放上來時照水位直接畫，不重播；
    // 之後越過一半才換：離開的從當下的透明度淡出（先慢後快），淡完了進來的再淡入（ease-out cubic）。
    // 換到一半又換回來，兩層都從當下的透明度接著動，還是不會同時出現。
    val planetA = remember { Animatable(if (wanted) 1f else 0f) }
    val swimA = remember { Animatable(if (wanted) 0f else 1f) }
    LaunchedEffect(wanted, reduced) {
        val leaving = if (wanted) swimA else planetA
        val coming = if (wanted) planetA else swimA
        if (reduced) {
            leaving.snapTo(0f)
            coming.snapTo(1f)
            return@LaunchedEffect
        }
        if (leaving.value > 0f) leaving.animateTo(0f, tween((OUT_MS * leaving.value).toInt(), easing = { it * it }))
        coming.animateTo(1f, tween(IN_MS, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)))
    }
    var t by remember { mutableFloatStateOf(0f) }
    var scene by remember { mutableStateOf<Scene?>(null) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(running, reduced, owner) {
        if (reduced || !running) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val base = withFrameMillis { it } - (t * 1000).toLong() // 從上次停下的地方接著動
            while (true) withFrameMillis { t = (it - base) / 1000f }
        }
    }
    Canvas(modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        val w = size.width / density
        val h = size.height / density
        val sc = scene?.takeIf { it.w == w && it.h == h } ?: Scene(w, h).also { scene = it }
        val bands = lanes(region(w, h, sc, waterTop?.div(density)))
        val tp = if (reduced) STILL_AT else t
        val tj = if (reduced) JELLY_STILL_AT else t
        val pa = planetA.value
        val ja = swimA.value
        scale(density, density, Offset.Zero) {
            if (pa > 0.003f) drawPlanet(sc, tp, color, pa, (1 - pa) * RISE)
            if (ja > 0.003f) drawJelly(bands, tj, color, ja)
        }
    }
}
