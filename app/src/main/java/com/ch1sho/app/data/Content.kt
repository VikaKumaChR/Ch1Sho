package com.ch1sho.app.data

import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ch1sho.app.R

/**
 * 內容的結構（小程式 data/cards.js、sources.js、assessment.js、opening.js）。
 * 文字都在字串資源裡（res/values/content_*.xml，tools/import_content.mjs 從小程式原樣產生）；這裡只放結構和規則。
 * 介面上和健康有關的句子都來自小程式的「健康事實白名單」（assessment.js BASIS）；出處只在卡冊顯示。
 */

// ---------- 「你知道吗」卡片 ----------

data class Card(
    val id: String,
    val cat: String,
    @StringRes val title: Int,
    @StringRes val question: Int,
    @ArrayRes val parts: Int,
    @StringRes val tip: Int,
    @StringRes val extra: Int?,
    val sources: List<String>,
)

object Cards {
    /** 卡冊的分頁順序 */
    val CATS = listOf("teeth", "history", "dentist", "tools")

    @StringRes
    fun catLabel(cat: String) = when (cat) {
        "teeth" -> R.string.card_cat_teeth
        "history" -> R.string.card_cat_history
        "dentist" -> R.string.card_cat_dentist
        else -> R.string.card_cat_tools
    }

    private fun c(id: String, cat: String, t: Int, q: Int, p: Int, tip: Int, extra: Int?, vararg src: String) =
        Card(id, cat, t, q, p, tip, extra, src.toList())

    val ALL: Map<String, Card> = listOf(
        c("H1", "history", R.string.card_h1_title, R.string.card_h1_question, R.array.card_h1_parts, R.string.card_h1_tip, R.string.card_h1_extra, "ZUBOVA26", "CN-NHC26-1"),
        c("K1", "teeth", R.string.card_k1_title, R.string.card_k1_question, R.array.card_k1_parts, R.string.card_k1_tip, R.string.card_k1_extra, "CN-NHC26-1", "CN-NHC26-3b"),
        c("T1", "tools", R.string.card_t1_title, R.string.card_t1_question, R.array.card_t1_parts, R.string.card_t1_tip, R.string.card_t1_extra, "CN-NHC26-4", "CN-NHC26-4b"),
        c("D1", "dentist", R.string.card_d1_title, R.string.card_d1_question, R.array.card_d1_parts, R.string.card_d1_tip, R.string.card_d1_extra, "CN-NHC26-8", "CN-NHC26-7"),
        c("K2", "teeth", R.string.card_k2_title, R.string.card_k2_question, R.array.card_k2_parts, R.string.card_k2_tip, R.string.card_k2_extra, "CN-NHC26-3b"),
        c("T2", "tools", R.string.card_t2_title, R.string.card_t2_question, R.array.card_t2_parts, R.string.card_t2_tip, R.string.card_t2_extra, "CN-NHC26-1c"),
        c("H2", "history", R.string.card_h2_title, R.string.card_h2_question, R.array.card_h2_parts, R.string.card_h2_tip, R.string.card_h2_extra, "ZUBOVA26", "CN-NHC26-2"),
        c("T3", "tools", R.string.card_t3_title, R.string.card_t3_question, R.array.card_t3_parts, R.string.card_t3_tip, R.string.card_t3_extra, "CN-NHC26-2"),
        c("K3", "teeth", R.string.card_k3_title, R.string.card_k3_question, R.array.card_k3_parts, R.string.card_k3_tip, null, "CN-NHC26-2"),
        c("D2", "dentist", R.string.card_d2_title, R.string.card_d2_question, R.array.card_d2_parts, R.string.card_d2_tip, null, "CN-NHC26-4b"),
        c("K4", "teeth", R.string.card_k4_title, R.string.card_k4_question, R.array.card_k4_parts, R.string.card_k4_tip, null, "CN-NHC26-3"),
        c("T4", "tools", R.string.card_t4_title, R.string.card_t4_question, R.array.card_t4_parts, R.string.card_t4_tip, null, "CN-NHC26-3b", "CN-NHC26-1b"),
        c("T5", "tools", R.string.card_t5_title, R.string.card_t5_question, R.array.card_t5_parts, R.string.card_t5_tip, null, "CN-NHC26-1c"),
        c("K5", "teeth", R.string.card_k5_title, R.string.card_k5_question, R.array.card_k5_parts, R.string.card_k5_tip, null, "CN-NHC26-3"),
        c("D3", "dentist", R.string.card_d3_title, R.string.card_d3_question, R.array.card_d3_parts, R.string.card_d3_tip, null, "CN-NHC26-6"),
        c("T6", "tools", R.string.card_t6_title, R.string.card_t6_question, R.array.card_t6_parts, R.string.card_t6_tip, null, "CN-NHC26-2b"),
        // 熬夜卡：完成過一次熬夜後護理就收進卡冊
        c("N1", "tools", R.string.card_n1_title, R.string.card_n1_question, R.array.card_n1_parts, R.string.card_n1_tip, null, "CN-NHC26-1", "CN-NHC26-3b"),
    ).associateBy { it.id }

    /** 每天抽卡的範圍（16 張；熬夜卡 N1 不在裡面） */
    /**
     * 卡冊裡每張卡左下角徽章的圖示（docs/DEVELOPMENT.md「卡片裝飾」）：講這張卡的主題，不講分類（分類已經在分頁標籤上）。
     * 只是裝飾，不是健康說法；想換哪一張，改這裡就好。
     */
    @DrawableRes
    fun badge(id: String): Int = when (id) {
        "H1" -> R.drawable.ms_history_edu // 約 5.9 萬年前處理過蛀牙
        "H2" -> R.drawable.ms_nature_people // 尼安德特人也用「牙籤」
        "K1" -> R.drawable.ms_routine // 早晚兩次（日和月）
        "K2" -> R.drawable.ms_cake // 甜食
        "K3" -> R.drawable.ms_search // 藏在牙縫裡的蛀牙
        "K4" -> R.drawable.ms_cookie // 糖
        "K5" -> R.drawable.ms_nutrition // 新鮮蔬果
        "T1" -> R.drawable.ms_science // 含氟牙膏
        "T2" -> R.drawable.ms_event_repeat // 牙刷多久換一次
        "T3" -> R.drawable.ms_gesture // 牙線
        "T4" -> R.drawable.ms_local_drink // 吃完先漱口
        "T5" -> R.drawable.ms_person // 一人一刷一口杯
        "T6" -> R.drawable.ms_water_drop // 沖牙器
        "D1" -> R.drawable.ms_stethoscope // 定期檢查
        "D2" -> R.drawable.ms_face // 戴牙套的青少年
        "D3" -> R.drawable.ms_medical_services // 牙齒磕傷
        "N1" -> R.drawable.ms_bedtime // 熬夜
        else -> R.drawable.ms_dentistry
    }

    val ORDER = listOf("H1", "K1", "T1", "D1", "K2", "T2", "H2", "T3", "K3", "D2", "K4", "T4", "T5", "K5", "D3", "T6")

    data class Reveal(val full: Boolean, val shown: Int)

    /** 揭示規則：今天完成幾次（最多 3）就揭示幾段；3 次都完成才完整解鎖（今天可以試試、收進卡冊） */
    fun reveal(parts: Int, count: Int): Reveal {
        val n = count.coerceIn(0, 3)
        return Reveal(full = n >= 3, shown = if (n >= 3) parts else minOf(n, parts))
    }
}

// ---------- 出處（只在卡冊顯示） ----------

data class Source(
    val id: String,
    @StringRes val org: Int,
    @StringRes val doc: Int,
    @StringRes val region: Int,
    @StringRes val part: Int,
    @StringRes val summary: Int,
    val year: Int,
    val url: String,
)

object Sources {
    private const val NHC_URL =
        "https://www.nhc.gov.cn/ylyjs/gzdt/202609/a5d831441714460fb70d96791abd0553/files/3.2026%E5%B9%B4%E5%85%A8%E5%9B%BD%E7%88%B1%E7%89%99%E6%97%A5%E9%87%8D%E7%82%B9%E4%BA%BA%E7%BE%A4%E5%8F%A3%E8%85%94%E5%81%A5%E5%BA%B7%E6%A0%B8%E5%BF%83%E4%BF%A1%E6%81%AF.pdf"

    private fun s(id: String, org: Int, doc: Int, region: Int, part: Int, summary: Int, year: Int, url: String) =
        Source(id, org, doc, region, part, summary, year, url)

    val ALL: Map<String, Source> = listOf(
        s("CN-NHC26-1", R.string.src_cn_nhc26_1_org, R.string.src_cn_nhc26_1_doc, R.string.src_cn_nhc26_1_region, R.string.src_cn_nhc26_1_part, R.string.src_cn_nhc26_1_summary, 2026, NHC_URL),
        s("CN-NHC26-1b", R.string.src_cn_nhc26_1b_org, R.string.src_cn_nhc26_1b_doc, R.string.src_cn_nhc26_1b_region, R.string.src_cn_nhc26_1b_part, R.string.src_cn_nhc26_1b_summary, 2026, NHC_URL),
        s("CN-NHC26-1c", R.string.src_cn_nhc26_1c_org, R.string.src_cn_nhc26_1c_doc, R.string.src_cn_nhc26_1c_region, R.string.src_cn_nhc26_1c_part, R.string.src_cn_nhc26_1c_summary, 2026, NHC_URL),
        s("CN-NHC26-2", R.string.src_cn_nhc26_2_org, R.string.src_cn_nhc26_2_doc, R.string.src_cn_nhc26_2_region, R.string.src_cn_nhc26_2_part, R.string.src_cn_nhc26_2_summary, 2026, NHC_URL),
        s("CN-NHC26-2b", R.string.src_cn_nhc26_2b_org, R.string.src_cn_nhc26_2b_doc, R.string.src_cn_nhc26_2b_region, R.string.src_cn_nhc26_2b_part, R.string.src_cn_nhc26_2b_summary, 2026, NHC_URL),
        s("CN-NHC26-3", R.string.src_cn_nhc26_3_org, R.string.src_cn_nhc26_3_doc, R.string.src_cn_nhc26_3_region, R.string.src_cn_nhc26_3_part, R.string.src_cn_nhc26_3_summary, 2026, NHC_URL),
        s("CN-NHC26-3b", R.string.src_cn_nhc26_3b_org, R.string.src_cn_nhc26_3b_doc, R.string.src_cn_nhc26_3b_region, R.string.src_cn_nhc26_3b_part, R.string.src_cn_nhc26_3b_summary, 2026, NHC_URL),
        s("CN-NHC26-4", R.string.src_cn_nhc26_4_org, R.string.src_cn_nhc26_4_doc, R.string.src_cn_nhc26_4_region, R.string.src_cn_nhc26_4_part, R.string.src_cn_nhc26_4_summary, 2026, NHC_URL),
        s("CN-NHC26-4b", R.string.src_cn_nhc26_4b_org, R.string.src_cn_nhc26_4b_doc, R.string.src_cn_nhc26_4b_region, R.string.src_cn_nhc26_4b_part, R.string.src_cn_nhc26_4b_summary, 2026, NHC_URL),
        s("CN-NHC26-6", R.string.src_cn_nhc26_6_org, R.string.src_cn_nhc26_6_doc, R.string.src_cn_nhc26_6_region, R.string.src_cn_nhc26_6_part, R.string.src_cn_nhc26_6_summary, 2026, NHC_URL),
        s("CN-NHC26-7", R.string.src_cn_nhc26_7_org, R.string.src_cn_nhc26_7_doc, R.string.src_cn_nhc26_7_region, R.string.src_cn_nhc26_7_part, R.string.src_cn_nhc26_7_summary, 2026, NHC_URL),
        s("CN-NHC26-8", R.string.src_cn_nhc26_8_org, R.string.src_cn_nhc26_8_doc, R.string.src_cn_nhc26_8_region, R.string.src_cn_nhc26_8_part, R.string.src_cn_nhc26_8_summary, 2026, NHC_URL),
        s("ZUBOVA26", R.string.src_zubova26_org, R.string.src_zubova26_doc, R.string.src_zubova26_region, R.string.src_zubova26_part, R.string.src_zubova26_summary, 2026, "https://doi.org/10.1371/journal.pone.0347662"),
    ).associateBy { it.id }
}

// ---------- 開場的兩個版本（第一次進開場時隨機抽一個，存在開場進度裡） ----------

/** brand＝文字上方放品牌圖（預設桌面圖示，Prob06-1）；art＝B 版的線稿 */
data class Opening(val id: String, @StringRes val title: Int, @StringRes val body: Int, val brand: Boolean, @DrawableRes val art: Int?)

object Openings {
    val ALL = listOf(
        Opening("a", R.string.opening_a_title, R.string.opening_a_body, brand = true, art = null),
        Opening("b", R.string.opening_b_title, R.string.opening_b_body, brand = false, art = R.drawable.hook),
    )

    fun byId(id: String?) = ALL.firstOrNull { it.id == id }
    fun pick(r: Double = Math.random()) = ALL[minOf(ALL.size - 1, (r * ALL.size).toInt())]
}
