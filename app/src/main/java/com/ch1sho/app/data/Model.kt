package com.ch1sho.app.data

import kotlinx.serialization.Serializable

/**
 * 齿守在手機上的全部資料：一份 JSON 文件，存在 DataStore（data/Store.kt），只在本機。
 * 欄位名稱和小程式的本機儲存（tk.v1.* 的 key 與欄位）一致，之後要做「小程式資料匯入」時可以直接對應（docs/DEVELOPMENT.md 待確認）。
 * 資料結構要升級時：把 [CURRENT_VERSION] 加一，在 Store.kt 的 migrate() 寫轉換。
 */
@Serializable
data class AppData(
    val version: Int = CURRENT_VERSION,
    val profile: Profile = Profile(),
    /** 每天的刷牙紀錄（key＝邏輯上的一天 yyyy-MM-dd，一天從起床前兩小時開始） */
    val days: Map<String, Day> = emptyMap(),
    /** 每晚「刷完最後一次牙後只喝白開水」的紀錄 */
    val nights: Map<String, Night> = emptyMap(),
    /** 甜飲、甜食（點一下記一筆） */
    val sugar: Map<String, List<SugarEntry>> = emptyMap(),
    /** 開場（OOBE）的進度 */
    val oobe: OobeState = OobeState(),
    /** 護牙小測的答案（同意之後才寫入） */
    val assessment: SavedAssessment? = null,
    /** 每天抽到哪張「你知道吗」（抽過就固定） */
    val cardPlan: Map<String, String> = emptyMap(),
    /** 第一次記甜的之前看過「為什麼要記」的時間 */
    val sugarIntro: Long = 0,
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class Profile(
    /** 開始用齿守的那一天 */
    val startKey: String? = null,
    /** 起床、入睡時間（HH:mm）；起床決定一天的起點（起床前兩小時） */
    val wake: String? = null,
    val bed: String? = null,
    /** N2 的同意（問卷用途＋已滿 14 歲） */
    val consent: Consent? = null,
)

@Serializable
data class Consent(val questionnaire: Boolean, val age14: Boolean, val at: Long)

@Serializable
data class Day(
    val brushes: List<Brush> = emptyList(),
    /** 熬夜後護理出現了（回答會熬夜、而且睡前刷完 60 分鐘後還在用） */
    val late: Boolean = false,
    val lateAt: Long? = null,
    /** 問過「只喝白開水？」的時間 */
    val waterAskAt: Long? = null,
    val lateAnswer: LateAnswer? = null,
)

/** 一次刷牙。stage＝morning／midday／bedtime／late；不算數（沒滿兩分鐘）或該階段已完成時是空字串 */
@Serializable
data class Brush(
    val at: Long,
    val sec: Int,
    val ok: Boolean,
    val manual: Boolean = false,
    val backfill: Boolean = false,
    val stage: String = "",
)

@Serializable
data class LateAnswer(val late: Boolean, val at: Long)

/** intake＝water_only／other／unknown；source＝bedtime／morning／calendar／sugar */
@Serializable
data class Night(val intake: String, val source: String, val at: Long)

/**
 * 一筆甜飲（drink）或甜食（sweet）。睡前刷完牙之後才記的（afterBrush），那一晚自動記成 other；
 * 撤銷時用 prevNight 還原（小程式用 prevNight 是 undefined／null／物件三種狀態，這裡用 afterBrush 區分）。
 */
@Serializable
data class SugarEntry(
    val t: String,
    val at: Long,
    val afterBrush: Boolean = false,
    val prevNight: Night? = null,
)

@Serializable
data class OobeState(
    val node: String = "N0",
    val qIndex: Int = 0,
    /** 小測答案：選項序號；[NO_ANSWER]＝不想回答 */
    val answers: Map<String, Int> = emptyMap(),
    val done: Boolean = false,
    /** 開場結束了，但第一次計時刷牙還沒做（首頁顯示「第一次刷牙」） */
    val waitFirstBrush: Boolean = false,
    /** 抽到的開場版本 a／b（回到開場還是同一個） */
    val opening: String? = null,
    /** 開場金句的打字效果播過了（只播一次；docs/DEVELOPMENT.md「文字動效與自稱」）。不是個人資料，只是開場進度 */
    val openingTyped: Boolean = false,
)

@Serializable
data class SavedAssessment(val answers: Map<String, Int>, val at: Long)

const val NO_ANSWER = -2
