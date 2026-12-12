@file:OptIn(ExperimentalMaterial3Api::class)

package com.ch1sho.app.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.ch1sho.app.ui.LocalSnackbar
import com.ch1sho.app.ui.RecallSheet
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.WaterBackground
import com.ch1sho.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.ch1sho.app.data.T

private const val TOTAL_MS = 120_000L
private const val RING = 248f // dp，和小程式一樣
private const val CHAR_FADE_MS = 200f // 每個字浮現的淡入時間（小程式 .ch 的 200ms）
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
 * - 和小程式的差別：不放「明天這個時間提醒我」（Android 的提醒待確認）。
 */
@Composable
fun BrushScreen(d: AppData, route: BrushRoute, app: AppActions) {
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
        if (route.stage == "bedtime" && !st.bedtime) return "bedtime"
        return currentStage(st, now, data)
    }

    val start = remember { Records.checkLate(Records.ensureStart(d, loadNow), loadNow) }
    val stage = remember { stageFor(start, loadNow) }
    val title = stringResource(stageLabel(stage))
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
    var phase by rememberSaveable { mutableStateOf("ready") } // ready / running / paused / done
    var accum by rememberSaveable { mutableLongStateOf(0L) }
    var since by rememberSaveable { mutableLongStateOf(0L) }
    var resultOk by rememberSaveable { mutableStateOf(false) }
    var keptChars by rememberSaveable { mutableStateOf(-1) } // 提前結束時留下幾個字（-1＝全部）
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
        val total = dykFull?.let { it.chars.length + it.tip.length } ?: 0
        keptChars = if (ms >= TOTAL_MS) -1 else (total * ms / TOTAL_MS).toInt()
        accum = ms
        elapsed = ms
        val at = System.currentTimeMillis()
        val forced = if (route.again) stageFor(d, at) else if (route.stage == "bedtime" && stage == "bedtime") "bedtime" else null
        val sec = (ms / 1000).toInt()
        val (next, r) = Records.addBrush(d, at, sec, stage = forced)
        app.update { Records.addBrush(it, at, sec, stage = forced).first }
        showResult(r, next)
    }

    LaunchedEffect(phase) {
        while (phase == "running") {
            withFrameMillis { }
            val e = elapsedNow()
            elapsed = e.coerceAtMost(TOTAL_MS)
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

    // 從開場來的：刷完或先不刷，都直接結束開場（小程式會先問每天提醒；Android 的提醒待確認）
    fun finishOobe() {
        app.update { s -> Records.ensureStart(s, System.currentTimeMillis()).let { it.copy(oobe = it.oobe.copy(done = true, waitFirstBrush = false, node = "DONE")) } }
        app.nav.navigate(HomeRoute) { popUpTo(0) { inclusive = true } }
    }

    val progress = elapsed.toFloat() / TOTAL_MS
    val zones = stringArrayResource(R.array.zones)
    val cs = MaterialTheme.colorScheme
    val week = Records.weekLevel(d, loadNow)

    Box(Modifier.fillMaxSize()) {
        WaterBackground(week, week >= 1f - 1e-6f, animated = false, base = 0.dp)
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
                Box(Modifier.size(RING.dp), contentAlignment = Alignment.Center) {
                    if (phase == "done" && resultOk) {
                        CheckMorphCanvas(doneT.value, RING / 2 - 2f - 1.6f, cs.primary, Modifier.size(RING.dp))
                    } else {
                        CircularWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(RING.dp),
                            color = cs.primary,
                            trackColor = cs.secondaryContainer,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val left = ((TOTAL_MS - elapsed + 999) / 1000).coerceAtLeast(0)
                            Text("%d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.displayLarge)
                            if (phase == "running" || phase == "paused") {
                                Text(
                                    stringResource(R.string.zone_to, zones[minOf(3, (elapsed / 30_000).toInt())]),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.primary,
                                )
                            } else if (phase == "done") {
                                Text(stringResource(R.string.brush_done_early), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Gap(16.dp)
                if (phase == "done" && !resultOk) {
                    Text(stringResource(R.string.brush_early_note), style = MaterialTheme.typography.bodyLarge)
                    Gap(16.dp)
                }
                if (dykFull != null && !backfilled && phase != "ready") DykBlock(dykFull, elapsed, phase == "done" && !resultOk, keptChars, reduced)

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
 * 你知道吗：前幾輪已經解鎖的段落直接顯示，這一輪的那一段接在後面隨計時逐字浮現（字先佔位、只改透明度，版面不跳）。
 * 提前結束：已經浮現的字留著，還沒浮現的去掉，後面接「……」。
 */
@Composable
private fun DykBlock(dyk: Dyk, elapsed: Long, early: Boolean, kept: Int, reduced: Boolean) {
    val cs = MaterialTheme.colorScheme
    val total = dyk.chars.length + dyk.tip.length
    fun alpha(i: Int): Float {
        if (kept >= 0 && early) return if (i < kept) 1f else 0f
        val at = (i + 1).toFloat() / total * TOTAL_MS
        if (reduced) return if (elapsed >= at) 1f else 0f
        return ((elapsed - at) / CHAR_FADE_MS).coerceIn(0f, 1f)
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
