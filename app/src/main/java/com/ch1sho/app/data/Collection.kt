package com.ch1sho.app.data

/**
 * 卡冊（小程式 utils/collection.js）：
 * - 每天的「你知道吗」從還沒收進卡冊的卡裡隨機抽（同一天固定：用日期當種子）；抽過的日子存在 cardPlan，之後改規則也不會換卡。
 * - 那天早上、午間、睡前三次都完成，當天那張卡才收進卡冊；沒完成就不解鎖，也不提示。熬夜卡 N1：完成過一次熬夜後護理就解鎖。
 * - 35 歲以上（小測的年齡段）先抽照顧牙縫和定期檢查的卡（T3、D1）。全部收齊後從全部裡抽（複習）。
 */
object Collection {
    private val GUM_FIRST = listOf("T3", "D1")

    /** FNV-1a 32 位元（和小程式的 hashKey 一樣，抽到的卡才會一致） */
    fun hashKey(key: String): Long {
        var h = 2166136261L.toInt()
        for (ch in key) {
            h = h xor ch.code
            h *= 16777619
        }
        return h.toLong() and 0xFFFFFFFFL
    }

    data class Plan(val today: String, val ids: Map<String, String>, val byDay: Map<String, String>, val plan: Map<String, String>)

    /** 從開始那天一路算到今天：每天抽到哪張卡、哪些卡已經收進卡冊 */
    fun plan(d: AppData, now: Long): Plan {
        val today = Records.today(d, now)
        val start = d.profile.startKey ?: today
        val saved = d.cardPlan.toMutableMap()
        val over35 = Assessment.over35(d.assessment?.answers)
        val ids = linkedMapOf<String, String>()
        val byDay = linkedMapOf<String, String>()
        val n = T.diffDays(start, today)
        for (i in 0..n) {
            val key = T.addDays(start, i)
            var id = saved[key]
            if (id == null || id !in Cards.ALL) {
                val left = Cards.ORDER.filter { it !in ids }
                val pool0 = left.ifEmpty { Cards.ORDER }
                val pref = if (over35) pool0.filter { it in GUM_FIRST } else emptyList()
                val pool = pref.ifEmpty { pool0 }
                id = pool[(hashKey(key) % pool.size).toInt()]
                saved[key] = id
            }
            byDay[key] = id
            val st = Records.statusOf(d, key)
            if (st.count >= 3 && id !in ids) ids[id] = key
            if (st.lateDone && "N1" !in ids) ids["N1"] = key
        }
        // 還沒開始（沒有開始那天）時抽的只是暫時的，不存
        return Plan(today, ids, byDay, if (d.profile.startKey != null) saved else d.cardPlan)
    }

    fun collected(d: AppData, now: Long): Map<String, String> = plan(d, now).ids

    /** 今天的「你知道吗」 */
    fun cardFor(d: AppData, now: Long): Card {
        val p = plan(d, now)
        return Cards.ALL.getValue(p.byDay.getValue(p.today))
    }

    val TOTAL get() = Cards.ALL.size
}

/**
 * 2 週回顧（小程式 utils/metric.js）：比較第 1 週和第 2 週，三件事都用本來就有的紀錄，不多問。
 * - 刷牙：平均每天刷幾次（一天最多算 3 次）。目標：每天至少兩次（NHC26-1）。
 * - 甜飲和甜食：一週記了幾次。目標：比第 1 週少（NHC26-3b 只說減少量和次數，所以只和自己比）。
 * - 刷完最後一次牙後只喝白開水的晚上：第 2 週至少 5 晚，且比第 1 週多 2 晚；第 1 週已經 ≥ 6 晚的人另判「維持」。
 * 今天還沒過完，不算進去。
 */
object Metric {
    private const val BRUSH_GOAL = 2.0
    private const val NIGHT_GOAL = 5
    private const val NIGHT_GAIN = 2

    data class Week(val days: Int, val brushes: Int, val perDay: Double, val sugar: Int, val yes: Int, val unrecorded: Int)
    data class Review(
        val dayNo: Int,
        val w1: Week,
        val w2: Week,
        val finished: Boolean,
        val brushOk: Boolean,
        val sugarOk: Boolean,
        val sugarDiff: Int,
        val nightOk: Boolean,
        val nightMaintain: Boolean,
        val nightDiff: Int,
    )

    private fun week(d: AppData, start: String, today: String, from: Int): Week {
        var days = 0
        var brushes = 0
        var sugar = 0
        var yes = 0
        var unrecorded = 0
        for (i in from until from + 7) {
            val key = T.addDays(start, i)
            if (key >= today) break
            days += 1
            brushes += minOf(3, Records.statusOf(d, key).count)
            val s = Records.sugarCounts(d, key)
            sugar += s.drink + s.sweet
            val n = d.nights[key]
            if (n?.intake == "water_only") yes += 1 else if (n == null || n.intake == "unknown") unrecorded += 1
        }
        val perDay = if (days > 0) Math.round(brushes.toDouble() / days * 10) / 10.0 else 0.0
        return Week(days, brushes, perDay, sugar, yes, unrecorded)
    }

    fun review(d: AppData, now: Long): Review {
        val today = Records.today(d, now)
        val start = d.profile.startKey ?: today
        val w1 = week(d, start, today, 0)
        val w2 = week(d, start, today, 7)
        val finished = w2.days == 7
        return Review(
            dayNo = T.diffDays(start, today) + 1,
            w1 = w1,
            w2 = w2,
            finished = finished,
            brushOk = finished && w2.perDay >= BRUSH_GOAL,
            // 兩週都沒有記甜的，也算做到（沒有更少的空間）
            sugarOk = finished && (w2.sugar < w1.sugar || (w1.sugar == 0 && w2.sugar == 0)),
            sugarDiff = w2.sugar - w1.sugar,
            nightOk = finished && w2.yes >= NIGHT_GOAL && w2.yes - w1.yes >= NIGHT_GAIN,
            nightMaintain = finished && w1.yes >= 6 && w2.yes >= 6,
            nightDiff = w2.yes - w1.yes,
        )
    }
}
