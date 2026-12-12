package com.ch1sho.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 時間規則（小程式 utils/time.js）。
 * - 「一天」從起床前兩小時開始（預設起床 07:30 → 05:30；限制在 03:00～12:00），主題色、清單和「你知道吗」都在這時重置；
 *   不用午夜，熬夜後護理才不會被算到隔天。
 * - 日期一律用手機目前的時區換算（和小程式的 Date 一樣）。換時區之後，新的紀錄照新時區算，舊的紀錄不改（README 風險）。
 * - 時間窗口都是小程式的暫定值。
 */
object T {
    const val DEFAULT_WAKE = "07:30"
    const val DEFAULT_BED = "23:30"
    private const val DAY_START_MIN = 3 * 60
    private const val DAY_START_MAX = 12 * 60

    private fun zone(): ZoneId = ZoneId.systemDefault()

    fun parseHM(s: String): Int {
        val p = s.split(":")
        return p[0].toInt() * 60 + p[1].toInt()
    }

    fun fmtHM(min: Int): String {
        val m = ((min % 1440) + 1440) % 1440
        return "%02d:%02d".format(m / 60, m % 60)
    }

    /** 起床時間 → 一天的起點（起床前兩小時，限制在 03:00～12:00） */
    fun dayStartOf(wake: String?): Int = (parseHM(wake ?: DEFAULT_WAKE) - 120).coerceIn(DAY_START_MIN, DAY_START_MAX)

    fun clockMin(ts: Long): Int {
        val t = Instant.ofEpochMilli(ts).atZone(zone())
        return t.hour * 60 + t.minute
    }

    /** 鐘點分鐘換成「從一天的起點起算」的分鐘，避免跨午夜比較出錯 */
    fun logical(clock: Int, start: Int): Int = ((clock - start) % 1440 + 1440) % 1440

    fun dayKey(ts: Long, start: Int): String {
        val t = Instant.ofEpochMilli(ts).atZone(zone())
        val d = if (t.hour * 60 + t.minute < start) t.toLocalDate().minusDays(1) else t.toLocalDate()
        return d.toString()
    }

    fun keyToDate(key: String): LocalDate = LocalDate.parse(key)

    fun addDays(key: String, n: Int): String = keyToDate(key).plusDays(n.toLong()).toString()

    /** b − a 的天數 */
    fun diffDays(a: String, b: String): Int = ChronoUnit.DAYS.between(keyToDate(a), keyToDate(b)).toInt()

    /** 現在是 morning（早上刷牙時間）／night（晚上刷牙時間）／late（熬夜）／other */
    fun period(ts: Long, p: Profile): String {
        val start = dayStartOf(p.wake)
        val l = logical(clockMin(ts), start)
        val bed = logical(parseHM(p.bed ?: DEFAULT_BED), start)
        if (l >= bed + 60) return "late"
        if (l >= bed - 120) return "night"
        if (p.wake != null) {
            val w = logical(parseHM(p.wake), start)
            if (l >= w - 30 && l < w + 180) return "morning"
        } else {
            val c = clockMin(ts)
            if (c >= 5 * 60 && c < 11 * 60) return "morning" // 沒填起床時間：05:00–10:59
        }
        return "other"
    }

    /** 建議的刷牙時間：起床後 15 分鐘、入睡前 30 分鐘（小程式的預設提醒時間；Android 用在「第一次刷牙」卡） */
    fun suggestedTimes(p: Profile): Pair<String, String> =
        fmtHM(parseHM(p.wake ?: DEFAULT_WAKE) + 15) to fmtHM(parseHM(p.bed ?: DEFAULT_BED) - 30)

    /** 星期幾：0＝周日 … 6＝周六（和 JS getDay 一樣） */
    fun weekday(key: String): Int = keyToDate(key).dayOfWeek.value % 7
}
