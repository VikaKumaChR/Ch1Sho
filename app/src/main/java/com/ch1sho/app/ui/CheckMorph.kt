package com.ch1sho.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 刷滿兩分鐘：整個環變形成一個勾，同時周圍的星星閃兩下（小程式第九輪 Prob07，utils/wave.js ringToCheck／drawDone）。
 * - 環從 12 點鐘順時針走一圈 ↔ 勾從右上的尖端 C 往下到轉角 B、再往左上到尖端 A；四段各對一截。
 * - 勾的比例照 Material Symbols 的 check：兩筆都是 45°，短筆畫占全長 0.3；寬是環半徑的 1.1 倍，線寬從 4dp 變成 6dp。
 * - 時間：先停 0.25 秒讓人看到環滿了，再用彈簧（stiffness 100、damping 0.7）變成勾；星星在變形一半時開始，
 *   一顆顆錯開出現，每顆閃兩下（一下 0.75 秒）就消失；2.3 秒內全部結束，最後只留勾。
 * 和小程式的差別：Android 的計時環換成 Compose 官方的 CircularWavyProgressIndicator（沒有四段缺口），
 * 所以變形從一個完整的圓開始（沒有「缺口合上」那一段）。
 */
object CheckMorph {
    const val HOLD = 0.25f
    private const val STARS_AT = 0.4f
    private const val LIFE = 1.5f
    const val TOTAL = 2.3f
    private const val STIFFNESS = 100.0
    private const val DAMPING = 0.7
    private const val CHECK_W = 1.1f
    private const val CHECK_SHORT = 0.3f

    /** 星星：位置（環半徑的倍數）、半徑（dp）、比第一顆晚幾秒 */
    private val STARS = listOf(
        floatArrayOf(0.72f, -0.62f, 15f, 0f),
        floatArrayOf(-0.55f, 0.64f, 11f, 0.06f),
        floatArrayOf(-0.72f, -0.4f, 10f, 0.12f),
        floatArrayOf(0.36f, 0.72f, 7f, 0.18f),
        floatArrayOf(0.8f, 0.2f, 8f, 0.24f),
        floatArrayOf(0.06f, -0.82f, 7f, 0.3f),
    )

    /** 彈簧的位移（0 → 1，會稍微衝過頭再回來）：欠阻尼的階躍響應，質量 1 */
    fun spring(x: Float): Float {
        if (x <= 0f) return 0f
        val w = sqrt(STIFFNESS)
        val z = DAMPING
        val wd = w * sqrt(1 - z * z)
        return (1 - exp(-z * w * x) * (cos(wd * x) + (z * w / wd) * sin(wd * x))).toFloat()
    }

    private fun pieces(r: Float): List<Pair<Offset, Offset>> {
        val k = sqrt(0.5f)
        val w = CHECK_W * r
        val len = w / k
        val l1 = len * CHECK_SHORT
        val h = (len - l1) * k
        val a = Offset(-w / 2, h / 2 - l1 * k)
        val b = Offset(-w / 2 + l1 * k, h / 2)
        val c = Offset(w / 2, -h / 2)
        val m1 = (c + b) / 2f
        val m2 = (b + a) / 2f
        return listOf(c to m1, m1 to b, b to m2, m2 to a)
    }

    /** 第 t 秒（刷滿那一刻起算）；t ≥ TOTAL＝最後的勾 */
    fun DrawScope.drawDone(t: Float, ringRadius: Float, color: Color) {
        val end = t >= TOTAL
        val e = if (end) 1f else spring(t - HOLD)
        val cx = size.width / 2
        val cy = size.height / 2
        val start = -PI.toFloat() / 2
        val seg = PI.toFloat() / 2
        val stroke = 4.dp.toPx() + 2.dp.toPx() * e.coerceIn(0f, 1f)
        pieces(ringRadius).forEachIndexed { i, (p0, p1) ->
            val path = Path()
            for (j in 0..24) {
                val u = j / 24f
                val a = start + seg * (i + u)
                val rx = cx + ringRadius * cos(a)
                val ry = cy + ringRadius * sin(a)
                val kx = cx + p0.x + (p1.x - p0.x) * u
                val ky = cy + p0.y + (p1.y - p0.y) * u
                val x = rx + (kx - rx) * e
                val y = ry + (ky - ry) * e
                if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (end) return
        STARS.forEach { s ->
            val u = (t - STARS_AT - s[3]) / LIFE
            if (u <= 0f || u >= 1f) return@forEach
            val twinkle = abs(sin(2 * PI * u)).pow(1.5).toFloat() // 一生閃兩下：亮→暗→亮→消失
            if (twinkle <= 0.01f) return@forEach
            val r = s[2].dp.toPx() * (0.35f + 0.65f * twinkle)
            translate(cx + s[0] * ringRadius, cy + s[1] * ringRadius) {
                rotate(0.45f * u * 180f / PI.toFloat(), pivot = Offset.Zero) {
                    drawPath(sparkle(r), color, alpha = twinkle)
                }
            }
        }
    }

    /** 四角星（像 ✦）：腰往裡收的四個尖角 */
    private fun sparkle(r: Float): Path {
        val k = 0.2f
        return Path().apply {
            moveTo(0f, -r)
            quadraticTo(r * k, -r * k, r, 0f)
            quadraticTo(r * k, r * k, 0f, r)
            quadraticTo(-r * k, r * k, -r, 0f)
            quadraticTo(-r * k, -r * k, 0f, -r)
            close()
        }
    }
}

@androidx.compose.runtime.Composable
fun CheckMorphCanvas(t: Float, ringRadiusDp: Float, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        with(CheckMorph) { drawDone(t, ringRadiusDp.dp.toPx(), color) }
    }
}
