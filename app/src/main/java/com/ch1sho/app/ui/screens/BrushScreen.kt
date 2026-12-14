@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.ch1sho.app.ui.screens

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import com.ch1sho.app.ui.BrushHaptics
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.BrushResult
import com.ch1sho.app.data.Cards
import com.ch1sho.app.data.Collection
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.Stages
import com.ch1sho.app.data.T
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.BackfillSheet
import com.ch1sho.app.ui.BedtimeSheet
import com.ch1sho.app.ui.BlockButton
import com.ch1sho.app.ui.BlockText
import com.ch1sho.app.ui.BlockTonal
import com.ch1sho.app.ui.BrushRoute
import com.ch1sho.app.ui.CheckMorph
import com.ch1sho.app.ui.CheckMorphCanvas
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.HomeRoute
import com.ch1sho.app.ui.OobeRoute
import com.ch1sho.app.ui.LocalSnackbar
import com.ch1sho.app.ui.RecallSheet
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TOTAL_MS = 120_000L
private const val RING = 248f // dp，和小程式一樣

/**
 * 計時環的波浪（docs/DEVELOPMENT.md「波浪參數」）：
 * - 官方預設的波長 15dp 是給 48dp 的指示器用的（WaveSize token）；放到 248dp 會變成約 51 個波，看起來像鋸齒（Prob04-2）。
 *   MD3 progress indicators guidelines：波形要跟著尺寸縮放、不同尺寸比例一樣，
 *   所以波長按尺寸放大，讓一圈和 48dp 時一樣約 9 個波。
 * - 振幅（0～1，官方預設 1）降到 [WAVE_AMP]，波比較淺、比較平順；開頭 10% 和最後 5% 一樣是平的（照官方 indicatorAmplitude）。
 */
private const val WAVES_PER_TURN = 9
private const val WAVE_AMP = 0.25f
private val RING_WAVELENGTH = (2 * PI * (RING / 2 - 2f) / WAVES_PER_TURN).toFloat().dp
private val calmAmplitude: (Float) -> Float = { p -> if (p <= 0.1f || p >= 0.95f) 0f else WAVE_AMP }

/** MD3 standard easing（md.sys.motion.easing.standard；material3 1.5.0 MotionTokens.EasingStandardCubicBezier） */
private val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** 輪到的象限呼吸時最暗的透明度：低於這個值，淺色主題的對比會掉到 3:1 以下（docs/DEVELOPMENT.md「刷牙計時」對比表） */
private const val ACTIVE_MIN_ALPHA = 0.7f

/** MD3 extra-long4 = 1000ms：給不需要使用者操作的環境動效（ambient transitions） */
private const val PULSE_HALF_MS = 1000
private const val ZONE_MS = 30_000L // 每 30 秒換一區
private const val COUNTDOWN = 3 // 點刷牙提醒進來，「准备好牙刷」倒數幾秒後自動開始（小程式一樣）
private const val SENTENCE_FADE_MS = 300f // 每句淡入的時間（MD3 expressive slow effects 約 300ms，m3.material.io/styles/motion/overview/specs）
private const val SHEET_AFTER_MS = 1000L // 刷滿後先看到勾落定、星星在閃，再問只喝白開水（小程式第九輪）

/** 這一輪刷滿會解鎖的那一段：前幾輪已經解鎖的放在 prev，直接顯示；這一輪的那一段在 chars，第三輪還有 tip（今天可以試試） */
private data class Dyk(val question: String, val prev: String, val chars: String, val tip: String)

/**
 * 刷牙計時（小程式 pages/brush）。兩分鐘是國家衛健委的建議（CN-NHC26-1）；換區只是節奏提示。
 * - 計時環：Compose 官方的 M3 Expressive CircularWavyProgressIndicator（小程式是手刻的近似版本）。
 * - 計時用 SystemClock.elapsedRealtime 計算實際經過的時間：切到背景再回來也準，不需要背景服務。計時中螢幕保持常亮。
 * - 計時器下方逐字揭示「你知道吗」這一輪要解鎖的那一段；滿兩分鐘才算解鎖；提前結束時，已經浮現的字留著、但不算解鎖。
 * - stage＝bedtime：要提前睡的人從睡前那張卡進來，這一次刷滿兩分鐘就算睡前刷牙；again：刷完又吃了，再刷一次（算睡前或熬夜後護理）。
 * - 刷滿兩分鐘：環變形成勾＋星星閃兩下；睡前刷完的「只喝白開水？」晚 1 秒出來。
 * - from＝reminder（點刷牙提醒的通知）：「准备好牙刷」倒數 3 秒後自動開始（小程式一樣）；早上要先補問昨晚的話，答完才倒數。
 * - 和小程式的差別：不放「明天這個時間提醒我」：Android 的提醒每天都會發，不用續（docs/DEVELOPMENT.md「刷牙提醒」）。
 */
@Composable
fun BrushScreen(d: AppData, route: BrushRoute, app: AppActions, onDark: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val fromOobe = route.from == "oobe"
    val loadNow = rememberSaveable { System.currentTimeMillis() }

    // 現在刷，會算進哪個階段（熬夜後護理出現之後，睡前窗口裡的下一次就是它）
    fun stageFor(data: AppData, now: Long): String {
        val st = Records.statusOf(data, Records.today(data, now))
        if (route.again) return if (st.late && !st.lateDone) "late" else "bedtime"
        // 從睡前那一列提前來的：只有在提前範圍內（或睡前已經開放）才算睡前
        if (route.stage == "bedtime" && !st.bedtime &&
            (Stages.earlyBedtime(now, data.profile) || Stages.windowStarted("bedtime", now, data.profile))
        ) return "bedtime"
        return currentStage(st, now, data)
    }

    val start = remember { Records.checkLate(Records.ensureStart(d, loadNow), loadNow) }
    val stage = remember { stageFor(start, loadNow) }
    val title = stringResource(stageLabel(stage))
    // 睡前和熬夜後護理的計時頁用深色版（App.kt 換色票；docs/DEVELOPMENT.md「刷牙計時 → 睡前的深色版」）
    SideEffect { onDark(stage == "bedtime" || stage == "late") }
    val haptics = remember { BrushHaptics(context) }
    val canBackfill = remember { stage in Records.backfillable(start, loadNow) }
    var showRecall by remember { mutableStateOf(Records.needsRecall(start, Records.today(start, loadNow))) }

    // 第一次刷牙可能在開場裡：先定下開始那天，每日卡才會存下來
    LaunchedEffect(Unit) {
        app.update { s0 ->
            val s = Records.checkLate(Records.ensureStart(s0, loadNow), loadNow)
            s.copy(cardPlan = Collection.plan(s, loadNow).plan)
        }
    }

    val dykFull = remember {
        val st = Records.statusOf(start, Records.today(start, loadNow))
        if (stage == "late" || st.has(stage)) null else {
            val card = Collection.cardFor(start, loadNow)
            val parts = context.resources.getStringArray(card.parts)
            val before = Cards.reveal(parts.size, st.count)
            val next = Cards.reveal(parts.size, st.count + 1)
            val text = parts.drop(before.shown).take(next.shown - before.shown).joinToString("")
            val tip = if (next.full && !before.full) context.getString(card.tip) else ""
            if (text.isEmpty() && tip.isEmpty()) null
            else Dyk(context.getString(card.question), parts.take(before.shown).joinToString(""), text, tip)
        }
    }

    // ---------- 計時 ----------
    var phase by rememberSaveable { mutableStateOf("ready") } // ready / countdown / running / paused / done
    var countdown by rememberSaveable { mutableIntStateOf(COUNTDOWN) }
    var autoStarted by rememberSaveable { mutableStateOf(false) } // 從提醒進來的倒數只自動開始一次
    var accum by rememberSaveable { mutableLongStateOf(0L) }
    var since by rememberSaveable { mutableLongStateOf(0L) }
    var resultOk by rememberSaveable { mutableStateOf(false) }
    var keptChars by rememberSaveable { mutableStateOf(-1) } // 提前結束時留下幾個字（-1＝全部）
    var buzzedZone by rememberSaveable { mutableIntStateOf(0) } // 已經震過的換區（0＝還沒有；第一區不震）
    var elapsed by remember { mutableLongStateOf(accum) }
    var bedStep by remember { mutableStateOf<String?>(null) }
    var showBackfill by remember { mutableStateOf(false) }
    var backfilled by rememberSaveable { mutableStateOf(false) }
    val doneT = remember { Animatable(if (phase == "done") CheckMorph.TOTAL else 0f) }

    fun elapsedNow() = accum + if (phase == "running") SystemClock.elapsedRealtime() - since else 0L

    fun showResult(r: BrushResult, next: AppData) {
        resultOk = r.ok
        phase = "done"
        scope.launch {
            if (r.ok && !reduced) {
                doneT.snapTo(0f)
                launch { doneT.animateTo(CheckMorph.TOTAL, tween((CheckMorph.TOTAL * 1000).toInt(), easing = LinearEasing)) }
            } else doneT.snapTo(CheckMorph.TOTAL)
            if (r.ok && Records.needsWater(next, r.key)) {
                if (!reduced) delay(SHEET_AFTER_MS)
                bedStep = "water"
            }
        }
    }

    fun finish(ms: Long) {
        if (phase == "done") return
        // 提前結束：留下已經出現的句子（最後一句要刷滿才出現）
        keptChars = if (ms >= TOTAL_MS) -1 else dykFull?.let { dyk ->
            dykUnits(dyk).filter { it.second < TOTAL_MS && it.second <= ms }.maxOfOrNull { it.first.last + 1 } ?: 0
        } ?: 0
        accum = ms
        elapsed = ms
        val at = System.currentTimeMillis()
        val forced = if (route.again) stageFor(d, at) else if (route.stage == "bedtime" && stage == "bedtime") "bedtime" else null
        val sec = (ms / 1000).toInt()
        val (next, r) = Records.addBrush(d, at, sec, stage = forced)
        app.update { s ->
            val n = Records.addBrush(s, at, sec, stage = forced).first
            // 開場結束後還沒刷過、從提醒進來刷滿了：「第一次刷牙」也算完成（從首頁的卡進來的走 finishOobe）
            if (r.ok && !fromOobe && n.oobe.waitFirstBrush && !n.oobe.done) n.copy(oobe = n.oobe.copy(done = true, waitFirstBrush = false, node = "DONE")) else n
        }
        if (ms >= TOTAL_MS) haptics.done()
        showResult(r, next)
    }

    // 從提醒進來：不用先補問昨晚的話，「准备好牙刷」倒數 3 秒後自動開始
    LaunchedEffect(showRecall) {
        if (route.from == "reminder" && !autoStarted && !showRecall && phase == "ready") {
            autoStarted = true
            countdown = COUNTDOWN
            phase = "countdown"
        }
    }
    LaunchedEffect(phase) {
        if (phase != "countdown") return@LaunchedEffect
        while (countdown > 0) {
            delay(1000)
            countdown -= 1
        }
        since = SystemClock.elapsedRealtime()
        phase = "running"
    }

    LaunchedEffect(phase) {
        while (phase == "running") {
            withFrameMillis { }
            val e = elapsedNow()
            elapsed = e.coerceAtMost(TOTAL_MS)
            // 換區時震一次（從背景回來跳過好幾區也只震一次）；刷滿的震動在 finish
            val z = minOf(3, (e / ZONE_MS).toInt())
            if (e < TOTAL_MS && z > buzzedZone) {
                buzzedZone = z
                haptics.zoneChanged()
            }
            if (e >= TOTAL_MS) finish(TOTAL_MS)
        }
    }

    // 計時中螢幕保持常亮
    val view = LocalView.current
    DisposableEffect(phase) {
        view.keepScreenOn = phase == "running"
        onDispose { view.keepScreenOn = false }
    }

    fun leave() {
        if (!app.nav.popBackStack()) app.nav.navigate(HomeRoute)
    }

    // 從開場來的：刷完或先不刷，都先問每天提醒（N9，和小程式一樣），再結束開場。
    // 從首頁「第一次刷牙」來的（開場已經走完、問過提醒了）：直接結束
    fun finishOobe() {
        val inOobe = !d.oobe.waitFirstBrush && !d.oobe.done
        app.update { s ->
            Records.ensureStart(s, System.currentTimeMillis()).let {
                if (inOobe) it.copy(oobe = it.oobe.copy(node = "N9", afterBrush = true))
                else it.copy(oobe = it.oobe.copy(done = true, waitFirstBrush = false, node = "DONE"))
            }
        }
        if (inOobe) app.nav.navigate(OobeRoute(node = "N9")) { popUpTo(0) { inclusive = true } }
        else app.nav.navigate(HomeRoute) { popUpTo(0) { inclusive = true } }
    }

    val progress = elapsed.toFloat() / TOTAL_MS
    val zones = stringArrayResource(R.array.zones)
    val cs = MaterialTheme.colorScheme
    // 計時頁是任務中的頁面，不放一週進度的水波（docs/DEVELOPMENT.md「水波的使用範圍」）
    // 外層的 Scaffold 是透明的，沒給內容色（預設黑色）；睡前的深色版要明確用 onSurface，不然沒指定顏色的字（你知道吗）會是黑字
    CompositionLocalProvider(LocalContentColor provides cs.onSurface) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (!fromOobe) IconButton(::leave) { Sym(R.drawable.ms_arrow_back, contentDescription = stringResource(R.string.back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Gap(16.dp)
                val zone = minOf(3, (elapsed / ZONE_MS).toInt())
                Box(Modifier.size(RING.dp), contentAlignment = Alignment.Center) {
                    if (phase == "done" && resultOk) {
                        CheckMorphCanvas(doneT.value, RING / 2 - 2f - 1.6f, cs.primary, Modifier.size(RING.dp))
                    } else {
                        if (phase == "running" || phase == "paused") {
                            ZoneQuadrants(zone, pulsing = phase == "running" && !reduced, reduced = reduced, Modifier.matchParentSize())
                        }
                        CircularWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(RING.dp),
                            color = cs.primary,
                            trackColor = cs.secondaryContainer,
                            amplitude = calmAmplitude,
                            wavelength = RING_WAVELENGTH,
                            waveSpeed = WavyProgressIndicatorDefaults.CircularWavelength, // 線速度維持官方預設的 15dp/s，波長拉長後一個波要走約 5.5 秒
                        )
                        // 中間的時間：膠囊（MD3 full 圓角），不屬於任何象限，畫在象限上面，不會被高亮蓋到；倒數時是倒數的秒數
                        Surface(shape = CircleShape, color = cs.surfaceContainerHigh) {
                            val left = ((TOTAL_MS - elapsed + 999) / 1000).coerceAtLeast(0)
                            Text(
                                if (phase == "countdown") "$countdown" else "%d:%02d".format(left / 60, left % 60),
                                Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.displayMedium,
                            )
                        }
                    }
                }
                Gap(16.dp)
                // 換區的文字移到計時環下面（不壓在象限上）；和象限高亮講同一件事，要不要只留給讀屏見 docs/DEVELOPMENT.md 待確認
                if (phase == "countdown") {
                    Text(stringResource(R.string.brush_get_ready), style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant)
                    Gap(16.dp)
                } else if (phase == "running" || phase == "paused") {
                    // 第一區「先刷右上」（一開始沒有東西可以換），之後「换到…」
                    Text(
                        if (zone == 0) stringResource(R.string.zone_first, zones[0]) else stringResource(R.string.zone_to, zones[zone]),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.primary,
                    )
                    Gap(16.dp)
                } else if (phase == "done" && !resultOk) {
                    Text(stringResource(R.string.brush_done_early), style = MaterialTheme.typography.titleMedium)
                    Gap(8.dp)
                }
                if (phase == "done" && !resultOk) {
                    Text(stringResource(R.string.brush_early_note), style = MaterialTheme.typography.bodyLarge)
                    Gap(16.dp)
                }
                if (dykFull != null && !backfilled && phase != "ready" && phase != "countdown") DykBlock(dykFull, elapsed, phase == "done" && !resultOk, phase == "done" && resultOk, keptChars, reduced)

                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (phase) {
                        "ready" -> {
                            BlockButton(stringResource(R.string.btn_start_two_min), {
                                since = SystemClock.elapsedRealtime()
                                phase = "running"
                            })
                            if (canBackfill) BlockText(stringResource(R.string.btn_already)) { showBackfill = true }
                            if (fromOobe) BlockText(stringResource(R.string.btn_later_continue), ::finishOobe)
                        }
                        "countdown" -> {} // 倒數時沒有按鈕（小程式一樣）；要離開按返回
                        "running" -> {
                            BlockTonal(stringResource(R.string.btn_pause)) {
                                accum = elapsedNow()
                                phase = "paused"
                            }
                            BlockText(stringResource(R.string.btn_stop_early)) { finish(elapsedNow()) }
                        }
                        "paused" -> {
                            BlockButton(stringResource(R.string.btn_resume), {
                                since = SystemClock.elapsedRealtime()
                                phase = "running"
                            })
                            BlockText(stringResource(R.string.btn_stop_early)) { finish(accum) }
                        }
                        else -> {
                            if (fromOobe) BlockButton(stringResource(R.string.btn_continue), ::finishOobe)
                            else BlockButton(stringResource(R.string.btn_back_today), ::leave)
                        }
                    }
                }
            }
        }
    }
    }

    if (showRecall) {
        RecallSheet { v ->
            val now = System.currentTimeMillis()
            app.update { Records.setNight(it, T.addDays(Records.today(it, now), -1), v, "morning", now) }
            showRecall = false
        }
    }
    if (showBackfill) {
        BackfillSheet(stringResource(stageLabel(stage)), onConfirm = {
            val at = System.currentTimeMillis()
            val (next, r) = Records.backfill(d, stage, at)
            app.update { Records.backfill(it, stage, at).first }
            showBackfill = false
            if (r.ok) {
                backfilled = true
                elapsed = TOTAL_MS
                showResult(r, next)
            }
        }, onCancel = { showBackfill = false })
    }
    bedStep?.let { step ->
        val key = Records.today(d, System.currentTimeMillis())
        BedtimeSheet(
            step = step,
            onWater = { yes ->
                val at = System.currentTimeMillis()
                val next = Records.answerWater(d, key, yes, at)
                app.update { Records.answerWater(it, key, yes, at) }
                bedStep = when {
                    !yes -> "eat"
                    Records.needsLateQuestion(next, key) -> "late"
                    else -> {
                        scope.launch { snackbar.showSnackbar(context.getString(R.string.snack_good_night)) }
                        null
                    }
                }
            },
            onLate = { late ->
                app.update { Records.answerLate(it, key, late, System.currentTimeMillis()) }
                bedStep = null
                scope.launch { snackbar.showSnackbar(context.getString(if (late) R.string.snack_see_you_later else R.string.snack_good_night)) }
            },
            onClose = { bedStep = null },
        )
    }
}

/**
 * 這一輪要揭示的那段拆成句子（以。！？；結尾，後面的引號、括號跟著前一句），每句的字元範圍（在 chars＋tip 裡）和出現時間。
 * 一句一句對齊換區：0:00、0:30、1:00、1:30；最後一句（第三輪是「今天可以试试」那句）和勾一起（＝TOTAL_MS）。
 * 句子比 5 句多：最後一句照樣和勾一起，其他平均分到四個換區。只有一句：只在刷滿時出現（docs/DEVELOPMENT.md「刷牙計時 → 你知道吗的節奏」）。
 */
private fun dykUnits(dyk: Dyk): List<Pair<IntRange, Long>> {
    val ranges = mutableListOf<IntRange>()
    val c = dyk.chars
    var start = 0
    var i = 0
    while (i < c.length) {
        if (c[i] in SENTENCE_ENDS) {
            var e = i
            while (e + 1 < c.length && c[e + 1] in SENTENCE_CLOSERS) e++
            ranges += start..e
            start = e + 1
            i = e
        }
        i++
    }
    if (start < c.length) ranges += start until c.length
    if (dyk.tip.isNotEmpty()) ranges += c.length until c.length + dyk.tip.length
    val n = ranges.size
    val k = n - 1
    return ranges.mapIndexed { j, r -> r to if (j == n - 1) TOTAL_MS else (if (k <= 4) j else j * 4 / k) * ZONE_MS }
}

private const val SENTENCE_ENDS = "。！？；!?"
private const val SENTENCE_CLOSERS = "”’」』）)"

/**
 * 你知道吗：前幾輪已經解鎖的段落直接顯示，這一輪的那一段一句一句出現（[dykUnits]；句子先佔位、只改透明度，版面不跳）。
 * 刷滿：最後一句和勾一起淡入。提前結束：已經出現的句子留著，還沒出現的去掉，後面接「……」。
 */
@Composable
private fun DykBlock(dyk: Dyk, elapsed: Long, early: Boolean, doneOk: Boolean, kept: Int, reduced: Boolean) {
    val cs = MaterialTheme.colorScheme
    val units = remember(dyk) { dykUnits(dyk) }
    val last = remember { Animatable(if (doneOk) 1f else 0f) }
    val lastSpec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    LaunchedEffect(doneOk) {
        if (!doneOk) return@LaunchedEffect
        if (reduced) last.snapTo(1f) else last.animateTo(1f, lastSpec)
    }
    fun alpha(i: Int): Float {
        if (kept >= 0 && early) return if (i < kept) 1f else 0f
        val at = units.firstOrNull { i in it.first }?.second ?: return 1f
        if (at >= TOTAL_MS) return last.value
        if (reduced) return if (elapsed >= at) 1f else 0f
        return ((elapsed - at) / SENTENCE_FADE_MS).coerceIn(0f, 1f)
    }
    val chars = if (early && kept >= 0) dyk.chars.take(kept) else dyk.chars
    val tip = if (early && kept >= 0) dyk.tip.take((kept - dyk.chars.length).coerceAtLeast(0)) else dyk.tip
    if (early && dyk.prev.isEmpty() && chars.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(stringResource(R.string.dyk_label), style = MaterialTheme.typography.labelLarge, color = cs.primary)
        Text(dyk.question, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)
        if (dyk.prev.isNotEmpty() || chars.isNotEmpty()) {
            Text(
                buildAnnotatedString {
                    append(dyk.prev)
                    chars.forEachIndexed { i, c -> withStyle(SpanStyle(color = cs.onSurface.copy(alpha = alpha(i)))) { append(c) } }
                    if (early && chars.isNotEmpty()) append(stringResource(R.string.dyk_more))
                },
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (tip.isNotEmpty()) {
            val n = dyk.chars.length
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = cs.primary.copy(alpha = alpha(n)))) { append(stringResource(R.string.dyk_try)) }
                    tip.forEachIndexed { i, c -> withStyle(SpanStyle(color = cs.onSurface.copy(alpha = alpha(n + i)))) { append(c) } }
                },
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/**
 * 換區的方位（docs/DEVELOPMENT.md「計時器方位」）：照 Prob04-1 的十字，把計時環裡面分成四個象限。
 * - 順序和文字一樣：右上 → 右下 → 左下 → 左上，每 30 秒換一次；剛好和進度環走過的那四分之一對齊。
 * - 「右上」是使用者自己的右上（看著螢幕的方向），畫面不做鏡像。
 * - 形狀是 MaterialShapes 的 Fan（四分之一圓、圓角），旋轉 90° 放到四個象限；位置全部從這個元件實際的尺寸算，不寫死座標。
 * - 沒輪到的象限：surfaceContainerLow（很淡，只讓人看到「分成四塊」）；輪到的：primary，透明度只在 70%～100% 之間慢慢呼吸（動效 M5）——
 *   亮暗各 1000ms（MD3 extra-long4、standard easing，沒有過衝），一個循環 2 秒＝每秒 0.5 次，遠低於 WCAG 2.3.1 的每秒 3 次。
 * - 對比：每一組主題色（淺色、深色各 5 組）下，輪到的和其他象限至少 3:1，呼吸最暗時也是（WCAG 1.4.11；tools/check_contrast.mjs 實算，
 *   淺色最暗 3.04:1）。第 2 輪用 primaryContainer 55%～100% 只有 1.17:1／1.06:1（Prob07）。
 * - 暫停時、系統移除動畫時：不呼吸，改成靜態的高亮。
 */
@Composable
private fun ZoneQuadrants(zone: Int, pulsing: Boolean, reduced: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val fan = MaterialShapes.Fan.toPath()
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(pulsing) {
        if (!pulsing) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        while (true) {
            pulse.animateTo(0f, tween(PULSE_HALF_MS, easing = StandardEasing))
            pulse.animateTo(1f, tween(PULSE_HALF_MS, easing = StandardEasing))
        }
    }
    // 換到下一個象限：新的慢慢亮起來、舊的慢慢退掉（motionScheme 的 slow effects）
    val weights = (0..3).map { q ->
        animateFloatAsState(
            targetValue = if (q == zone) 1f else 0f,
            animationSpec = if (reduced) snap() else MaterialTheme.motionScheme.slowEffectsSpec(),
            label = "zone$q",
        )
    }
    Canvas(modifier) {
        val c = center
        val ringStroke = 4.dp.toPx() // WavyProgressIndicatorDefaults 的 circular stroke（ActiveThickness 4dp）
        val gap = 6.dp.toPx() // 象限之間沿著十字留的縫
        val inset = 10.dp.toPx() // 和波浪環之間留的距離（含波的振幅）
        val inner = size.minDimension / 2 - ringStroke - inset
        // Fan 的大圓角最遠到邊長的 1.08 倍左右；除以 1.09 讓它不碰到環
        val side = (inner - gap / 2) / 1.09f
        for (q in 0..3) {
            val w = weights[q].value
            val active = cs.primary.copy(alpha = ACTIVE_MIN_ALPHA + (1f - ACTIVE_MIN_ALPHA) * pulse.value)
            val color = lerp(cs.surfaceContainerLow, active, w)
            rotate(90f * q, pivot = c) {
                // 右上象限：Fan 的直角在左下（靠近圓心）、圓弧在右上
                translate(left = c.x + gap / 2, top = c.y - gap / 2 - side) {
                    scale(side, side, pivot = Offset.Zero) { drawPath(fan, color) }
                }
            }
        }
    }
}
