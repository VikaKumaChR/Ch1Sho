package com.ch1sho.app.data

/**
 * 開場（OOBE）的步驟（小程式 utils/oobe.js、pages/oobe）。中途離開，下次從同一步繼續。
 * N0 開場 → N1 知道怎麼護牙嗎 →（N1K 三個要點）→ N2 用途與同意 →（同意）N3 小測 → N4R 結果 → N5 齿守會怎麼陪你 → N6 現在一起刷？→ N9 每天提醒你嗎？
 *
 * 和小程式的差別（docs/DEVELOPMENT.md「刷牙提醒」）：小程式的 N7（設定提醒時間）和 N9（每天用微信提醒）合成一步 N9：
 * Android 的提醒時間照作息算，不用另外選。
 * - 現在不是刷牙時間（小程式會進 N7）→ N9 → 結束開場，首頁顯示「第一次刷牙」。
 * - N6 的「先设提醒」（小程式 → N7）→ N9 → 同上。
 * - 從開場去刷牙，刷完「继续」或「稍后再刷，先继续」（小程式 → N9）→ N9 → 結束開場（[OobeState.afterBrush]）。
 */
object Oobe {
    const val EXIT_WAIT = "EXIT_WAIT" // 結束開場，等第一次計時刷牙
    const val BRUSH = "BRUSH"

    /** 進度條（小程式 PROGRESS，百分比） */
    val PROGRESS = mapOf("N1" to 8, "N1K" to 12, "N2" to 16, "N3" to 20, "N4R" to 64, "N5" to 76, "N6" to 84, "N9" to 96) // N9 用小程式 N9 的 96

    /** 開場到同意（N0～N2）還沒開始答題：一律中性灰 */
    val GRAY_NODES = setOf("N0", "N1", "N1K", "N2")

    /** 會跟著評估變色的步驟（結果之後換回首頁的起點顏色，進首頁時不跳色） */
    val ASSESS_NODES = setOf("N0", "N1", "N1K", "N2", "N3", "N4R")

    fun next(node: String, action: String, hasScored: Boolean, period: String): String = when (node) {
        "N0" -> "N1"
        "N1" -> if (action == "unsure") "N1K" else "N2"
        "N1K" -> "N2"
        "N2" -> if (action == "agree") "N3" else "N5"
        "N3" -> if (hasScored) "N4R" else "N5"
        "N4R" -> "N5"
        "N5" -> if (period in setOf("morning", "night", "late")) "N6" else "N9"
        "N6" -> if (action == "brush") BRUSH else "N9"
        else -> EXIT_WAIT
    }
}
