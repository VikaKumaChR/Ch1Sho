package com.ch1sho.app.data

import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ch1sho.app.R

/**
 * 護牙小測（小程式 data/assessment.js）：題目、選項分數、評估規則。文字在 res/values/content_assessment.xml。
 * - 題目後面不加說明；每題都有「不想回答」（介面上是最後一個選項）。
 * - 評估結果是習慣提示，不是診斷；等級只用顏色和圖示表達，不顯示分數或等級文字。
 * - 計分題 score 0＝良好、1＝值得留意、2＝需要多照顧。依據（白名單代號）寫在小程式的 basis。
 */
data class Question(
    val id: String,
    val cat: String,
    @StringRes val text: Int,
    @ArrayRes val options: Int?,
    val scores: List<Int> = emptyList(),
    @StringRes val good: Int? = null,
    @StringRes val tip: Int? = null,
    /** 前一題的答案是這個時不問（例如幾乎不喝甜飲，就不問怎麼喝） */
    val skipIf: Pair<String, Int>? = null,
    val optionCount: Int = scores.size,
)

object Assessment {
    val QUESTIONS = listOf(
        Question("S1", "sugar", R.string.q_s1_text, R.array.q_s1_options, listOf(0, 1, 2), R.string.q_s1_good, R.string.q_s1_tip),
        Question("S2", "sugar", R.string.q_s2_text, R.array.q_s2_options, listOf(0, 1, 2), R.string.q_s2_good, R.string.q_s2_tip, skipIf = "S1" to 0),
        Question("S3", "sugar", R.string.q_s3_text, R.array.q_s3_options, listOf(0, 1, 2), R.string.q_s3_good, R.string.q_s3_tip),
        Question("N1", "night", R.string.q_n1_text, R.array.q_n1_options, listOf(0, 1, 2), R.string.q_n1_good, R.string.q_n1_tip),
        Question("C1", "clean", R.string.q_c1_text, R.array.q_c1_options, listOf(0, 1, 2), R.string.q_c1_good, R.string.q_c1_tip),
        Question("C2", "clean", R.string.q_c2_text, R.array.q_c2_options, listOf(0, 1, 2), R.string.q_c2_good, R.string.q_c2_tip),
        Question("C3", "clean", R.string.q_c3_text, R.array.q_c3_options, listOf(0, 1, 2), R.string.q_c3_good, R.string.q_c3_tip),
    )

    /** 不計分：熬夜（選「1～2 晚」以上，建議最後多一條）、作息時間（一天的起點）、年齡段（只調整「你知道吗」的順序） */
    val LATE = Question("R1", "rhythm", R.string.q_r1_text, R.array.q_r1_options, tip = R.string.q_r1_tip, optionCount = 4)
    private const val LATE_TIP_FROM = 1
    val TIMES = Question("R2", "rhythm", R.string.q_r2_text, null)
    val AGE = Question("Y1", "you", R.string.q_y1_text, R.array.q_y1_options, optionCount = 5)

    /** 題目順序：先從最輕鬆的糖分開始，最後才問年齡段 */
    val FLOW = listOf("S1", "S2", "S3", "N1", "C1", "C2", "C3", "R1", "R2", "Y1")

    /** 結果頁「最值得先做的一件事」的優先順序 */
    private val PRIORITY = listOf("N1", "S2", "S1", "S3", "C1", "C2", "C3")

    fun byId(id: String): Question = (QUESTIONS + listOf(LATE, TIMES, AGE)).first { it.id == id }

    /** 類別圖示（Material Symbols Rounded） */
    @DrawableRes
    fun catIcon(cat: String) = when (cat) {
        "sugar" -> R.drawable.ms_cake_fill1
        "night" -> R.drawable.ms_bedtime_fill1
        "clean" -> R.drawable.ms_dentistry_fill1
        "rhythm" -> R.drawable.ms_schedule_fill1
        else -> R.drawable.ms_accessibility_new
    }

    /** 評估結果的圖示（植物的三個階段；不用勾、叉或警告） */
    @DrawableRes
    fun resultIcon(level: String) = when (level) {
        "risk" -> R.drawable.ms_psychiatry_fill1
        "watch" -> R.drawable.ms_potted_plant_fill1
        else -> R.drawable.ms_local_florist_fill1
    }

    fun answered(a: Map<String, Int>, q: Question): Boolean {
        val v = a[q.id] ?: return false
        return v >= 0 && v < q.optionCount
    }

    fun skipped(a: Map<String, Int>, q: Question): Boolean = q.skipIf?.let { (id, v) -> a[id] == v } ?: false

    /** 等級：已回答的計分題平均起來（小程式的暫定門檻）；沒有任何答案時是 null（開場保持中性灰） */
    fun levelOf(a: Map<String, Int>): String? {
        val scored = QUESTIONS.filter { answered(a, it) && !skipped(a, it) }
        if (scored.isEmpty()) return null
        val total = scored.sumOf { it.scores[a.getValue(it.id)] }
        val ratio = total / (2.0 * scored.size)
        return if (ratio < 0.25) "good" else if (ratio <= 0.5) "watch" else "risk"
    }

    /** 開場的顏色狀態：gray／good／watch／risk */
    fun stateOf(a: Map<String, Int>): String = levelOf(a) ?: "gray"

    /**
     * stepId：「最值得先做的一件事」來自哪一題（R1＝熬夜那一條；null＝都做得不錯，step 是「继续保持」）。
     * stepCat：那一題的類別，用來挑結果卡片上的類別圖示（docs/DEVELOPMENT.md「類別圖示」）；「继续保持」講的是睡前只喝白开水，算 night。
     */
    data class Result(
        val level: String,
        @StringRes val goods: List<Int>,
        @StringRes val step: Int,
        @StringRes val tips: List<Int>,
        val stepId: String? = null,
    ) {
        val stepCat: String get() = stepId?.let { byId(it).cat } ?: "night"
    }

    fun evaluate(a: Map<String, Int>): Result? {
        val level = levelOf(a) ?: return null
        val scored = QUESTIONS.filter { answered(a, it) && !skipped(a, it) }
        fun score(q: Question) = q.scores[a.getValue(q.id)]
        val goods = scored.filter { score(it) == 0 }.take(2).map { it.good!! }
        val weak = PRIORITY.map(::byId).filter { answered(a, it) && !skipped(a, it) && score(it) > 0 }
        val tips = weak.map { it.tip!! }.toMutableList()
        val ids = weak.map { it.id }.toMutableList()
        // 熬夜不計分，只在建議的最後多一條
        if (answered(a, LATE) && a.getValue(LATE.id) >= LATE_TIP_FROM) {
            tips += LATE.tip!!
            ids += LATE.id
        }
        return Result(level, goods, tips.firstOrNull() ?: R.string.q_keep_going, tips, ids.firstOrNull())
    }

    /**
     * 日曆裡某一天的甜飲和甜食：一句建議。和小測同一套門檻、同一個順序（睡前 → 甜飲 → 甜食），
     * 只說一件事、說原因不說等級；沒有紀錄就不評（沒記不等於沒吃）。afterBrush＝那一晚因為刷完牙後記了甜的才算沒做到。
     */
    @StringRes
    fun dayDietNote(c: Records.SugarCounts, afterBrush: Boolean): Int? = when {
        afterBrush -> R.string.diet_note_afterbrush
        c.drink == 0 && c.sweet == 0 -> null
        c.drink >= 2 -> R.string.diet_note_drink
        c.sweet >= 2 -> R.string.diet_note_sweet
        else -> R.string.diet_note_fine
    }

    /** 年齡段 35 歲以上（Y1 的選項序號 ≥ 3）：只用於「你知道吗」的順序 */
    fun over35(a: Map<String, Int>?): Boolean = (a?.get("Y1") ?: -1) >= 3
}
