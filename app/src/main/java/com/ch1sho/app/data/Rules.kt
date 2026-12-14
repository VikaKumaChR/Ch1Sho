package com.ch1sho.app.data

/**
 * 每日階段、打卡紀錄、主題色、一週水位（小程式 utils/stages.js、records.js、theme.js、week.js）。
 * 全部是純函式：傳入 AppData，回傳新的 AppData 或計算結果，存檔由 Repo 負責。
 *
 * 和小程式的差別：Android 沒有第一輪的舊資料，所以第一輪的舊規則（legacy 日子、v1→v2 遷移、deck 1 卡片輪換、
 * randomSince／h1Kept）沒有搬過來；新開始的人在小程式也是走同一套新規則（deck 2、從第一天就隨機抽卡）。
 */
object Stages {
    const val MIN_SEC = 120 // 每次至少兩分鐘（CN-NHC26-1）
    val ALL = listOf("morning", "midday", "bedtime") // 「一天三次」
    /**
     * 每日階段的開放時間全部從開場填的作息算，不寫死鐘點（docs/DEVELOPMENT.md「每日階段與提前開始」）；沒回答作息題＝預設 07:30／23:30。
     * 用預設作息算出來剛好是小程式的 11:00 和 18:00；Prob09：小程式的睡前固定 18:00、提前固定 3 小時，都沒用到入睡時間。
     */
    private const val MIDDAY_AFTER_WAKE_MIN = 210 // 午間：起床後 3.5 小時
    private const val BEDTIME_BEFORE_BED_MIN = 330 // 睡前：入睡前 5.5 小時，到下一個一天的起點

    /** 提前開始：只有睡前，而且只在睡前開放前這幾分鐘內（＝入睡前 6 小時起）。待確認 30／60／90，確認前用最短的 */
    const val EARLY_BEDTIME_MIN = 30
    const val LATE_GAP_MIN = 60 // 睡前刷完牙後，至少過 60 分鐘還在用齿守，熬夜後護理才出現

    /** 午間、睡前的開放時間（從一天的起點算起的分鐘；跨午夜也對）。睡前不早於午間 */
    private fun windows(p: Profile): Pair<Int, Int> {
        val start = T.dayStartOf(p.wake)
        val wake = T.logical(T.parseHM(p.wake ?: T.DEFAULT_WAKE), start)
        val bed = T.logical(T.parseHM(p.bed ?: T.DEFAULT_BED), start)
        val m = (wake + MIDDAY_AFTER_WAKE_MIN).coerceAtMost(1439)
        val b = (bed - BEDTIME_BEFORE_BED_MIN).coerceIn(m, 1439)
        return m to b
    }

    private fun logicalAt(ts: Long, p: Profile) = T.logical(T.clockMin(ts), T.dayStartOf(p.wake))

    /** 這個時間點落在哪個階段的窗口 */
    fun stageAt(ts: Long, p: Profile): String {
        val l = logicalAt(ts, p)
        val (m, b) = windows(p)
        return when {
            l < m -> "morning"
            l < b -> "midday"
            else -> "bedtime"
        }
    }

    /** 這個階段的窗口開始了沒有（補記只能記已經開始的階段） */
    fun windowStarted(stage: String, ts: Long, p: Profile): Boolean {
        val (m, b) = windows(p)
        val start = when (stage) {
            "morning" -> 0
            "midday" -> m
            else -> b // bedtime、late
        }
        return logicalAt(ts, p) >= start
    }

    /** 這個階段的窗口還剩幾分鐘（早上到午間開始、睡前到下一個一天的起點）；用在提醒通知自動收掉的時間 */
    fun minutesLeft(stage: String, ts: Long, p: Profile): Int {
        val (m, _) = windows(p)
        val end = if (stage == "morning") m else 1440
        return (end - logicalAt(ts, p)).coerceAtLeast(0)
    }

    /** 現在可以提前開始睡前那一次嗎：睡前還沒開放，但在開放前 [EARLY_BEDTIME_MIN] 分鐘內 */
    fun earlyBedtime(ts: Long, p: Profile): Boolean =
        !windowStarted("bedtime", ts, p) && windowStarted("bedtime", ts + EARLY_BEDTIME_MIN * 60_000L, p)

    fun okBrushes(d: Day?): List<Brush> = d?.brushes.orEmpty().filter { it.ok }

    fun status(d: Day?, night: Night?): Status {
        val ok = okBrushes(d)
        fun has(s: String) = ok.any { it.stage == s }
        val late = d?.late == true
        return Status(
            morning = has("morning"),
            midday = has("midday"),
            bedtime = has("bedtime"),
            late = late,
            lateDone = late && has("late"),
            water = night?.intake == "water_only",
        )
    }

    fun lastBrushAt(d: Day?, stages: Set<String>? = null): Long? =
        okBrushes(d).filter { stages == null || it.stage in stages }.maxOfOrNull { it.at }
}

data class Status(
    val morning: Boolean,
    val midday: Boolean,
    val bedtime: Boolean,
    val late: Boolean,
    val lateDone: Boolean,
    val water: Boolean,
) {
    val count get() = (if (morning) 1 else 0) + (if (midday) 1 else 0) + (if (bedtime) 1 else 0)
    fun has(stage: String) = when (stage) {
        "morning" -> morning
        "midday" -> midday
        "bedtime" -> bedtime
        "late" -> lateDone
        else -> false
    }
}

data class BrushResult(val key: String, val ok: Boolean, val stage: String)

object Records {
    private const val KEEP_DAYS = 400

    fun dayStart(d: AppData) = T.dayStartOf(d.profile.wake)
    fun today(d: AppData, now: Long) = T.dayKey(now, dayStart(d))

    /** 開始用齿守的那天（第一次進首頁或第一次刷牙時定下） */
    fun ensureStart(d: AppData, now: Long): AppData =
        if (d.profile.startKey != null) d else d.copy(profile = d.profile.copy(startKey = today(d, now)))

    fun day(d: AppData, key: String): Day = d.days[key] ?: Day()

    private fun <V> prune(m: Map<String, V>): Map<String, V> =
        if (m.size <= KEEP_DAYS) m else m.toSortedMap().entries.toList().takeLast(KEEP_DAYS).associate { it.key to it.value }

    private fun saveDay(d: AppData, key: String, day: Day) = d.copy(days = prune(d.days + (key to day)))

    fun statusOf(d: AppData, key: String): Status = Stages.status(d.days[key], d.nights[key])

    /** 新的一次刷牙屬於哪個階段：看時間窗口，已經完成的階段不重複算 */
    private fun assignStage(day: Day, at: Long, p: Profile): String {
        val st = Stages.status(day, null)
        val w = Stages.stageAt(at, p)
        if (w == "bedtime") {
            if (!st.bedtime) return "bedtime"
            if (day.late && !st.lateDone) return "late"
            return ""
        }
        return if (st.has(w)) "" else w
    }

    /** 記錄一次刷牙。計時滿 120 秒，或補記並勾了「刷滿兩分鐘」，才算數。 */
    fun addBrush(d: AppData, at: Long, sec: Int, manual: Boolean = false, backfill: Boolean = false, stage: String? = null): Pair<AppData, BrushResult> {
        val key = today(d, at)
        val day = day(d, key)
        val ok = manual || sec >= Stages.MIN_SEC
        val s = if (ok) (stage ?: assignStage(day, at, d.profile)) else ""
        val next = saveDay(d, key, day.copy(brushes = day.brushes + Brush(at, sec, ok, manual, backfill, s)))
        return next to BrushResult(key, ok, s)
    }

    /** 今天還能補記哪些階段：只限今天、窗口已經開始、還沒完成（熬夜後護理要已經出現） */
    fun backfillable(d: AppData, now: Long): List<String> {
        val st = Stages.status(day(d, today(d, now)), null)
        val list = Stages.ALL.filter { !st.has(it) && Stages.windowStarted(it, now, d.profile) }.toMutableList()
        if (st.late && !st.lateDone) list += "late"
        return list
    }

    fun backfill(d: AppData, stage: String, now: Long): Pair<AppData, BrushResult> {
        if (stage !in backfillable(d, now)) return d to BrushResult(today(d, now), false, "")
        return addBrush(d, now, Stages.MIN_SEC, manual = true, backfill = true, stage = stage)
    }

    fun setNight(d: AppData, key: String, intake: String, source: String, at: Long) =
        d.copy(nights = prune(d.nights + (key to Night(intake, source, at))))

    /** 睡前（或熬夜後護理）刷完後的確認：yes＝之後只喝白開水 */
    fun answerWater(d: AppData, key: String, yes: Boolean, at: Long): AppData {
        val next = saveDay(d, key, day(d, key).copy(waterAskAt = at))
        return if (yes) setNight(next, key, "water_only", "bedtime", at) else next
    }

    /** 「今晚會熬夜嗎？」的回答 */
    fun answerLate(d: AppData, key: String, late: Boolean, at: Long) =
        saveDay(d, key, day(d, key).copy(lateAnswer = LateAnswer(late, at)))

    /** 回答會熬夜之後，等使用者真的還醒著（睡前刷完牙後 ≥ 60 分鐘還打開齿守），才出現熬夜後護理 */
    fun checkLate(d: AppData, now: Long): AppData {
        val key = today(d, now)
        val day = day(d, key)
        if (day.late || day.lateAnswer?.late != true) return d
        val bt = Stages.lastBrushAt(day, setOf("bedtime")) ?: return d
        if (now - bt < Stages.LATE_GAP_MIN * 60_000L) return d
        return saveDay(d, key, day.copy(late = true, lateAt = now))
    }

    /** 睡前窗口裡最後一次算數的刷牙（包括吃完東西後多刷的那次） */
    private fun lastNightBrushAt(d: AppData, day: Day): Long? =
        Stages.okBrushes(day).filter {
            it.stage == "bedtime" || it.stage == "late" || (it.stage.isEmpty() && Stages.stageAt(it.at, d.profile) == "bedtime")
        }.maxOfOrNull { it.at }

    /** 睡前／熬夜後護理刷完，還沒回答「之後只喝白開水嗎」 */
    fun needsWater(d: AppData, key: String): Boolean {
        val day = day(d, key)
        if (!Stages.status(day, null).bedtime) return false
        val last = lastNightBrushAt(d, day) ?: return false
        val asked = maxOf(d.nights[key]?.at ?: 0L, day.waterAskAt ?: 0L)
        return last > asked
    }

    /**
     * 睡前刷了、但這一晚還沒做到「只喝白開水」時，首頁那張卡的下一步（小程式第八輪 Prob06）：
     * water＝刷完還沒回答過，問一次；again＝已經說了會吃、或刷完又記了甜的，再刷一次（計時），不再重複問同一題；空字串＝不用。
     */
    fun nightNext(d: AppData, key: String): String {
        val st = statusOf(d, key)
        if (!st.bedtime || st.water) return ""
        return if (needsWater(d, key)) "water" else "again"
    }

    /** 確認只喝白開水之後，才問「今晚會熬夜嗎？」（只問一次；熬夜後護理那次不再問） */
    fun needsLateQuestion(d: AppData, key: String): Boolean {
        val day = day(d, key)
        if (day.lateAnswer != null || day.late) return false
        val bt = Stages.lastBrushAt(day, setOf("bedtime")) ?: return false
        val n = d.nights[key] ?: return false
        return n.intake == "water_only" && n.at >= bt
    }

    /** 昨晚刷了睡前牙，但沒有每晚紀錄 → 早上補問一次 */
    fun needsRecall(d: AppData, todayKey: String): Boolean {
        val y = T.addDays(todayKey, -1)
        val start = d.profile.startKey
        if (start != null && y < start) return false
        if (d.nights[y] != null) return false
        return Stages.status(d.days[y], null).bedtime
    }

    /** 只能改今天和昨天的紀錄（小程式暫定：24 小時內） */
    fun canEditNight(key: String, todayKey: String) = key == todayKey || key == T.addDays(todayKey, -1)

    // ---------- 飲食紀錄（甜飲、甜食各點一下就記一筆，只存本機） ----------

    data class SugarCounts(val drink: Int, val sweet: Int)

    fun sugarCounts(d: AppData, key: String): SugarCounts {
        val list = d.sugar[key].orEmpty()
        return SugarCounts(list.count { it.t == "drink" }, list.count { it.t == "sweet" })
    }

    fun sugarIntroSeen(d: AppData) = d.sugarIntro > 0

    /** 記一筆。睡前刷完牙之後才記的，就是「刷完牙又吃了」：這一晚記成 other（撤銷時還原）。回傳新的資料和這一筆（含日期） */
    fun addSugar(d: AppData, type: String, at: Long): Pair<AppData, Pair<String, SugarEntry>> {
        val key = today(d, at)
        val day = day(d, key)
        val last = lastNightBrushAt(d, day)
        var next = d
        var entry = SugarEntry(if (type == "sweet") "sweet" else "drink", at)
        if (Stages.status(day, null).bedtime && last != null && at > last) {
            entry = entry.copy(afterBrush = true, prevNight = d.nights[key])
            next = setNight(next, key, "other", "sugar", at)
        }
        next = next.copy(sugar = prune(next.sugar + (key to (next.sugar[key].orEmpty() + entry))))
        return next to (key to entry)
    }

    /** 撤銷剛記的一筆（snackbar 的「撤销」） */
    fun removeSugar(d: AppData, key: String, entry: SugarEntry): AppData {
        val list = d.sugar[key].orEmpty()
        val i = list.indexOfLast { it.at == entry.at && it.t == entry.t }
        if (i < 0) return d
        var next = d.copy(sugar = d.sugar + (key to list.filterIndexed { j, _ -> j != i }))
        if (entry.afterBrush) {
            next = next.copy(nights = if (entry.prevNight != null) next.nights + (key to entry.prevNight) else next.nights - key)
        }
        return next
    }

    // ---------- 主題色（今天完成幾輪）：0 輪 s0 … 3 輪 s3，3 輪而且在熬夜 s4。顏色只當暗示，不做說明 ----------
    fun themeState(st: Status): Int = if (st.count >= 3) (if (st.late) 4 else 3) else st.count

    // ---------- 一週的進度（只用在背景的水波；一週＝週一到週日） ----------

    fun weekStart(today: String): String = T.addDays(today, -((T.weekday(today) + 6) % 7))

    /** 水位＝這一週完成的輪數 ÷（3 × 這一週裡從開始用齿守那天起的天數） */
    fun weekLevel(d: AppData, now: Long): Float {
        val today = today(d, now)
        val start = d.profile.startKey ?: today
        val first = weekStart(today)
        var done = 0
        var days = 0
        for (i in 0 until 7) {
            val key = T.addDays(first, i)
            if (key < start) continue
            days += 1
            if (key <= today) done += minOf(3, statusOf(d, key).count)
        }
        return if (days == 0) 0f else minOf(1f, done / (3f * days))
    }

    // ---------- 連續記錄（只用在桌面圖示：LauncherIcon.kt） ----------

    /**
     * 連續記錄了幾天。一天裡至少有一次算數的刷牙（計時滿兩分鐘，或補記並勾了「刷滿兩分鐘」）就算記錄了；「一天」照一天的起點算。
     * 今天還沒記錄的時候從昨天往回數：早上還沒刷牙，圖示不會先退回去。中間少一天就從頭數（待確認）。
     */
    fun streak(d: AppData, now: Long): Int {
        fun recorded(key: String) = Stages.okBrushes(d.days[key]).isNotEmpty()
        val today = today(d, now)
        var key = if (recorded(today)) today else T.addDays(today, -1)
        var n = 0
        while (recorded(key)) {
            n += 1
            key = T.addDays(key, -1)
        }
        return n
    }
}
