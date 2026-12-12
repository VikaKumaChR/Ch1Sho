package com.ch1sho.app.ui

import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 手繪線條的計算（純函式）：
 * - [Freehand]：perfect-freehand v1.2.3 的 Kotlin 移植（https://github.com/steveruizok/perfect-freehand，MIT License，
 *   Copyright (c) 2021 Stephen Ruiz Ltd；授權全文見 tools/licenses/LICENSE-perfect-freehand.txt）。照筆速模擬筆壓：快的地方細、轉彎處粗。
 * - [Sketch]：小程式 utils/planet.js 的曲線工具（Catmull-Rom、畫過頭、依筆速重新取點、小起伏）。
 */
typealias P2 = FloatArray

private fun p(x: Float, y: Float) = floatArrayOf(x, y)
private operator fun P2.plus(o: P2) = p(this[0] + o[0], this[1] + o[1])
private operator fun P2.minus(o: P2) = p(this[0] - o[0], this[1] - o[1])
private operator fun P2.times(s: Float) = p(this[0] * s, this[1] * s)
private fun neg(a: P2) = p(-a[0], -a[1])
private fun per(a: P2) = p(a[1], -a[0])
private fun dpr(a: P2, b: P2) = a[0] * b[0] + a[1] * b[1]
private fun len(a: P2) = hypot(a[0], a[1])
private fun uni(a: P2): P2 { val l = len(a); return if (l == 0f) p(0f, 0f) else p(a[0] / l, a[1] / l) }
private fun dist(a: P2, b: P2) = hypot(a[1] - b[1], a[0] - b[0])
private fun dist2(a: P2, b: P2): Float { val dx = a[0] - b[0]; val dy = a[1] - b[1]; return dx * dx + dy * dy }
private fun lrp(a: P2, b: P2, t: Float) = a + (b - a) * t
private fun rotAround(pt: P2, c: P2, r: Float): P2 {
    val s = sin(r); val co = cos(r)
    val px = pt[0] - c[0]; val py = pt[1] - c[1]
    return p(px * co - py * s + c[0], px * s + py * co + c[1])
}

object Freehand {
    private const val FIXED_PI = (PI + 1e-4).toFloat()

    data class Opts(
        val size: Float,
        val thinning: Float = 0.7f,
        val smoothing: Float = 0.55f,
        val streamline: Float = 0.35f,
        val simulatePressure: Boolean = true,
        val startTaper: Float = size * 5,
        val endTaper: Float = size * 6,
        val last: Boolean = true,
    )

    private class SP(val point: P2, val pressure: Float, var vector: P2, val distance: Float, val runningLength: Float)

    private fun strokePoints(input: List<P2>, o: Opts): List<SP> {
        if (input.isEmpty()) return emptyList()
        val t = 0.15f + (1 - o.streamline) * 0.85f
        var pts = input
        if (pts.size == 2) {
            val e = pts[1]
            pts = listOf(pts[0]) + (1 until 5).map { lrp(pts[0], e, it / 4f) }
        }
        if (pts.size == 1) pts = listOf(pts[0], pts[0] + p(1f, 1f))
        val out = mutableListOf(SP(p(pts[0][0], pts[0][1]), 0.25f, p(1f, 1f), 0f, 0f))
        var hasReachedMinimum = false
        var running = 0f
        var prev = out[0]
        val max = pts.size - 1
        for (i in 1 until pts.size) {
            val point = if (o.last && i == max) p(pts[i][0], pts[i][1]) else lrp(prev.point, pts[i], t)
            if (point[0] == prev.point[0] && point[1] == prev.point[1]) continue
            val d = dist(point, prev.point)
            running += d
            if (i < max && !hasReachedMinimum) {
                if (running < o.size) continue
                hasReachedMinimum = true
            }
            prev = SP(point, 0.5f, uni(prev.point - point), d, running)
            out += prev
        }
        out[0].vector = if (out.size > 1) out[1].vector else p(0f, 0f)
        return out
    }

    private fun radius(size: Float, thinning: Float, pressure: Float) = size * (0.5f - thinning * (0.5f - pressure))

    private fun simPressure(prev: Float, distance: Float, size: Float): Float {
        val r = min(1f, distance / size)
        return min(1f, prev + (min(1f, 1 - r) - prev) * (r * 0.275f))
    }

    /** 筆畫的外框（多邊形的點） */
    fun outline(input: List<P2>, o: Opts): List<P2> {
        val pts = strokePoints(input, o)
        if (pts.isEmpty() || o.size <= 0) return emptyList()
        val total = pts.last().runningLength
        val taperStart = o.startTaper
        val taperEnd = o.endTaper
        val minDist = (o.size * o.smoothing).pow(2)
        val left = mutableListOf<P2>()
        val right = mutableListOf<P2>()
        var prevPressure = pts.take(10).fold(pts[0].pressure) { acc, sp ->
            val pr = if (o.simulatePressure) simPressure(acc, sp.distance, o.size) else sp.pressure
            (acc + pr) / 2
        }
        var r = radius(o.size, o.thinning, pts.last().pressure)
        var firstRadius: Float? = null
        var prevVector = pts[0].vector
        var pl = pts[0].point
        var pr = pl
        var tl = pl
        var tr = pr
        var isPrevSharp = false
        for (i in pts.indices) {
            var pressure = pts[i].pressure
            val point = pts[i].point
            val vector = pts[i].vector
            val isLast = i == pts.size - 1
            if (!isLast && total - pts[i].runningLength < 3) continue
            if (o.thinning != 0f) {
                if (o.simulatePressure) pressure = simPressure(prevPressure, pts[i].distance, o.size)
                r = radius(o.size, o.thinning, pressure)
            } else r = o.size / 2
            if (firstRadius == null) firstRadius = r
            val rl = pts[i].runningLength
            val ts = if (rl < taperStart) { val x = rl / taperStart; x * (2 - x) } else 1f
            val te = if (total - rl < taperEnd) { val x = (total - rl) / taperEnd - 1; x * x * x + 1 } else 1f
            r = max(0.01f, r * min(ts, te))
            val nextVector = (if (isLast) pts[i] else pts[i + 1]).vector
            val nextDpr = if (isLast) 1f else dpr(vector, nextVector)
            val prevDpr = dpr(vector, prevVector)
            val isPointSharp = prevDpr < 0 && !isPrevSharp
            val isNextSharp = nextDpr < 0
            if (isPointSharp || isNextSharp) {
                val off = per(prevVector) * r
                var s = 0f
                while (s <= 1f) {
                    tl = rotAround(point - off, point, FIXED_PI * s); left += tl
                    tr = rotAround(point + off, point, FIXED_PI * -s); right += tr
                    s += 1f / 13f
                }
                pl = tl; pr = tr
                if (isNextSharp) isPrevSharp = true
                continue
            }
            isPrevSharp = false
            if (isLast) {
                val off = per(vector) * r
                left += point - off
                right += point + off
                continue
            }
            val off = per(lrp(nextVector, vector, nextDpr)) * r
            tl = point - off
            if (i <= 1 || dist2(pl, tl) > minDist) { left += tl; pl = tl }
            tr = point + off
            if (i <= 1 || dist2(pr, tr) > minDist) { right += tr; pr = tr }
            prevPressure = pressure
            prevVector = vector
        }
        val first = pts[0].point
        val lastP = if (pts.size > 1) pts.last().point else pts[0].point + p(1f, 1f)
        val startCap = mutableListOf<P2>()
        val endCap = mutableListOf<P2>()
        if (pts.size == 1) {
            if (!(taperStart > 0 || taperEnd > 0) || o.last) {
                val rr = firstRadius ?: r
                val start = first + uni(per(first - (first + p(1f, 1f)))) * -rr
                var s = 1f / 13f
                val dot = mutableListOf<P2>()
                while (s <= 1f) { dot += rotAround(start, first, FIXED_PI * 2 * s); s += 1f / 13f }
                return dot
            }
        } else {
            if (taperStart <= 0 && right.isNotEmpty()) {
                var s = 1f / 13f
                while (s <= 1f) { startCap += rotAround(right[0], first, FIXED_PI * s); s += 1f / 13f }
            }
            val dir = per(neg(pts.last().vector))
            if (taperEnd > 0) endCap += lastP else {
                val start = lastP + dir * r
                var s = 1f / 29f
                while (s < 1f) { endCap += rotAround(start, lastP, FIXED_PI * 3 * s); s += 1f / 29f }
            }
        }
        return left + endCap + right.reversed() + startCap
    }

    /** 外框 → 填滿的 Path（用二次曲線連中點，邊緣比較圓滑；小程式 planet.js fillOutline） */
    fun path(o: List<P2>): Path {
        val path = Path()
        if (o.size < 3) return path
        path.moveTo((o[0][0] + o[1][0]) / 2, (o[0][1] + o[1][1]) / 2)
        for (i in 1..o.size) {
            val a = o[i % o.size]
            val b = o[(i + 1) % o.size]
            path.quadraticTo(a[0], a[1], (a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
        }
        path.close()
        return path
    }
}

object Sketch {
    const val TAU = (2 * PI).toFloat()

    fun sine(x: Float) = (-(cos(PI * x) - 1) / 2).toFloat()

    fun back(x: Float): Float {
        val c = 0.9f * 1.525f
        return if (x < 0.5f) ((2 * x).pow(2) * ((c + 1) * 2 * x - c)) / 2
        else ((2 * x - 2).pow(2) * ((c + 1) * (x * 2 - 2) + c) + 2) / 2
    }

    fun frac(x: Float) = x - floor(x)

    fun hash(x: Float, y: Float): Float {
        val h = sin(x * 127.1 + y * 311.7) * 43758.5453
        return ((h - floor(h)) * 2 - 1).toFloat()
    }

    /** 閉合（closed）或開放的 Catmull-Rom → 密集的點 */
    fun catmull(points: List<P2>, perSeg: Int, closed: Boolean): List<P2> {
        val out = mutableListOf<P2>()
        val n = points.size
        val segs = if (closed) n else n - 1
        fun at(i: Int) = if (closed) points[((i % n) + n) % n] else points[i.coerceIn(0, n - 1)]
        for (i in 0 until segs) {
            val p0 = at(i - 1); val p1 = at(i); val p2 = at(i + 1); val p3 = at(i + 2)
            for (k in 0 until perSeg) {
                val t = k.toFloat() / perSeg
                val t2 = t * t
                val t3 = t2 * t
                out += p(
                    0.5f * (2 * p1[0] + (-p0[0] + p2[0]) * t + (2 * p0[0] - 5 * p1[0] + 4 * p2[0] - p3[0]) * t2 + (-p0[0] + 3 * p1[0] - 3 * p2[0] + p3[0]) * t3),
                    0.5f * (2 * p1[1] + (-p0[1] + p2[1]) * t + (2 * p0[1] - 5 * p1[1] + 4 * p2[1] - p3[1]) * t2 + (-p0[1] + 3 * p1[1] - 3 * p2[1] + p3[1]) * t3),
                )
            }
        }
        if (!closed) out += points[n - 1].copyOf()
        return out
    }

    /** 閉合曲線取一段（from、to 是 0～1 的比例，可以小於 0 或大於 1＝繞過起點） */
    fun openPart(loop: List<P2>, from: Float, to: Float): List<P2> {
        val n = loop.size
        val a = (from * n).roundJs()
        val b = (to * n).roundJs()
        return (a..b).map { loop[((it % n) + n) % n].copyOf() }
    }

    /** JS 的 Math.round（.5 往正無窮） */
    private fun Float.roundJs(): Int = floor(this + 0.5f).toInt()

    /** 兩頭順著切線方向多畫一點（畫過頭） */
    fun overshoot(poly: List<P2>, px: Float): List<P2> {
        val n = poly.size
        if (n < 2) return poly
        fun ext(a: P2, b: P2): P2 {
            val dx = a[0] - b[0]; val dy = a[1] - b[1]
            val l = hypot(dx, dy).takeIf { it != 0f } ?: 1f
            return p(a[0] + dx / l * px, a[1] + dy / l * px)
        }
        return listOf(ext(poly[0], poly[1])) + poly + listOf(ext(poly[n - 1], poly[n - 2]))
    }

    /** 依「筆速」重新取點：轉彎處（曲率大）慢、點密；直的地方快、點疏 */
    fun penPath(poly: List<P2>, count: Int, slow: Float): List<P2> {
        val n = poly.size
        if (n < 3) return poly
        val len = FloatArray(n - 1) { i -> hypot(poly[i + 1][0] - poly[i][0], poly[i + 1][1] - poly[i][1]).takeIf { it != 0f } ?: 1e-6f }
        val k = FloatArray(n)
        for (i in 1 until n - 1) {
            val a1 = atan2(poly[i][1] - poly[i - 1][1], poly[i][0] - poly[i - 1][0])
            val a2 = atan2(poly[i + 1][1] - poly[i][1], poly[i + 1][0] - poly[i][0])
            var d = abs(a2 - a1)
            if (d > PI) d = TAU - d
            k[i] = d / ((len[i - 1] + len[i]) / 2)
        }
        val kmax = k.max().takeIf { it != 0f } ?: 1f
        val v = k.map { max(0.25f, 1 - slow * (it / kmax).pow(0.7f)) }
        val time = FloatArray(n)
        for (i in 0 until n - 1) time[i + 1] = time[i] + len[i] / ((v[i] + v[i + 1]) / 2)
        val total = time[n - 1]
        val out = mutableListOf<P2>()
        var j = 0
        for (s in 0 until count) {
            val t = total * s / (count - 1)
            while (j < n - 2 && time[j + 1] < t) j += 1
            val u = (t - time[j]) / ((time[j + 1] - time[j]).takeIf { it != 0f } ?: 1f)
            out += p(poly[j][0] + (poly[j + 1][0] - poly[j][0]) * u, poly[j][1] + (poly[j + 1][1] - poly[j][1]) * u)
        }
        return out
    }

    /** 手畫的小起伏：每 4 個點一個隨機值，中間線性接起來，沿法線推開；shift＝整條往旁邊錯開多少（第二遍用） */
    fun rough(points: List<P2>, seed: Float, amp: Float, shift: Float = 0f): List<P2> {
        val n = points.size
        val step = 4
        val keys = (0..ceil(n / step.toFloat()).toInt() + 1).map { hash(it * 1.7f + seed, seed * 3.1f) * amp }
        return points.mapIndexed { i, pt ->
            val a = points[max(0, i - 1)]
            val b = points[min(n - 1, i + 1)]
            val tx = b[0] - a[0]; val ty = b[1] - a[1]
            val l = hypot(tx, ty).takeIf { it != 0f } ?: 1f
            val kk = i.toFloat() / step
            val k0 = floor(kk).toInt()
            val o = keys[k0] + (keys[k0 + 1] - keys[k0]) * (kk - k0) + shift
            p(pt[0] - ty / l * o, pt[1] + tx / l * o)
        }
    }

    fun scale(points: List<P2>, s: Float) = points.map { p(it[0] * s, it[1] * s) }

    fun ellipseArc(rx: Float, ry: Float, from: Float, to: Float, count: Int): List<P2> =
        (0..count).map { val a = from + (to - from) * it / count; p(rx * cos(a), ry * sin(a)) }

    fun pt(x: Float, y: Float) = p(x, y)

    @Suppress("unused")
    fun round(x: Float) = x.roundToInt()
}
