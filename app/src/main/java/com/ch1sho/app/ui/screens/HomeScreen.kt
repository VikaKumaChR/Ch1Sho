@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.ch1sho.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.Stages
import com.ch1sho.app.data.Status
import com.ch1sho.app.data.T
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.BackfillSheet
import com.ch1sho.app.ui.BedtimeSheet
import com.ch1sho.app.ui.BlockButton
import com.ch1sho.app.ui.BlockText
import com.ch1sho.app.ui.BrushRoute
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.LocalSnackbar
import com.ch1sho.app.ui.RecallSheet
import com.ch1sho.app.ui.SectionHeader
import com.ch1sho.app.ui.Sheet
import com.ch1sho.app.ui.SheetTitle
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.dateWithWeekday
import kotlinx.coroutines.launch

/** 睡前的時段開始前多久，可以從睡前那張卡提早去計時（小程式第六輪暫定：3 小時，預設 15:00 起） */
private const val EARLY_BEDTIME_MIN = 180

@androidx.annotation.StringRes
fun stageLabel(id: String) = when (id) {
    "morning" -> R.string.stage_morning
    "midday" -> R.string.stage_midday
    "bedtime" -> R.string.stage_bedtime
    "late" -> R.string.stage_late
    else -> R.string.brush_title
}

@androidx.annotation.StringRes
private fun stageSub(id: String) = when (id) {
    "morning" -> R.string.sub_morning
    "midday" -> R.string.sub_midday
    "bedtime" -> R.string.sub_bedtime
    else -> R.string.sub_late
}

/**
 * 一張階段卡：state＝on（已完成）／mixed（睡前刷了，但沒確認只喝白開水）／off；
 * act＝backfill（補記）／water（問一次只喝白開水）／again（吃了以後再刷一次）／early（睡前提早：直接去計時）；
 * 沒有動作而且還沒做的（時段還沒到）停用——不能提前確認。start＝顯示「开始刷」；again＝顯示「再刷一次」。
 */
private data class StageItem(val id: String, val state: ToggleableState, val act: String, val start: Boolean, val again: Boolean) {
    val disabled get() = state == ToggleableState.Off && act.isEmpty()
}

/** 現在這個時段要刷的（和計時頁的判斷一樣） */
fun currentStage(st: Status, now: Long, d: AppData): String {
    val w = Stages.stageAt(now, d.profile)
    return if (w == "bedtime" && st.bedtime && st.late && !st.lateDone) "late" else w
}

private fun stageItems(d: AppData, st: Status, now: Long, cur: String, waitFirst: Boolean): List<StageItem> {
    val can = Records.backfillable(d, now)
    val ids = Stages.ALL + if (st.late) listOf("late") else emptyList()
    val next = Records.nightNext(d, Records.today(d, now))
    return ids.map { id ->
        val state = when (id) {
            "late" -> if (st.lateDone) ToggleableState.On else ToggleableState.Off
            "bedtime" -> if (st.bedtime) (if (st.water) ToggleableState.On else ToggleableState.Indeterminate) else ToggleableState.Off
            else -> if (st.has(id)) ToggleableState.On else ToggleableState.Off
        }
        var act = ""
        if (state == ToggleableState.Off && id in can) act = "backfill"
        if (state == ToggleableState.Indeterminate) act = if (next == "again") "again" else "water"
        // 要提前睡（睡前的時段 3 小時內就開始）：點睡前那張卡的核取方塊，直接去計時，刷滿兩分鐘算睡前刷牙
        if (id == "bedtime" && state == ToggleableState.Off && act.isEmpty() && !waitFirst &&
            Stages.windowStarted("bedtime", now + EARLY_BEDTIME_MIN * 60_000L, d.profile)
        ) act = "early"
        StageItem(
            id = id,
            state = state,
            act = act,
            start = id == cur && state == ToggleableState.Off && !waitFirst,
            again = act == "again" && !(st.late && !st.lateDone),
        )
    }
}

/**
 * 今天（小程式 pages/home）。層級（README「首頁層級」）：
 * - 第一層 hero：第一次刷牙（只在還沒完成第一次計時刷牙時出現）。
 * - 第二層：區段「刷牙」（分段清單：左邊核取方塊，點沒勾的＝補記；「开始刷」只在現在這個時段那一列）、區段「甜饮和甜食」。
 * - 背景水波＝這一週的進度（畫在 App.kt，只有這一頁水面會動）。
 * - 甜飲、甜食的卡片在 DietCard.kt。「你知道吗」在計時頁揭示，這裡不顯示解鎖進度。
 */
@Composable
fun HomeScreen(d: AppData, now: Long, app: AppActions) {
    val today = Records.today(d, now)
    val st = Records.statusOf(d, today)
    val waitFirst = d.oobe.waitFirstBrush && !d.oobe.done
    val cur = currentStage(st, now, d)
    val items = stageItems(d, st, now, cur, waitFirst)
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var bedStep by remember { mutableStateOf<String?>(null) }
    var backfillStage by remember { mutableStateOf<String?>(null) }

    // 打開這一頁：定下開始那天、看熬夜後護理該不該出現
    LaunchedEffect(today, now / 60_000) {
        app.update { Records.checkLate(Records.ensureStart(it, now), now) }
    }

    fun snack(text: String) = scope.launch { snackbar.showSnackbar(text) }

    fun onWater(yes: Boolean) {
        val at = System.currentTimeMillis()
        val next = Records.answerWater(d, today, yes, at)
        app.update { Records.answerWater(it, today, yes, at) }
        when {
            !yes -> bedStep = "eat"
            Records.needsLateQuestion(next, today) -> bedStep = "late"
            else -> {
                bedStep = null
                snack(context.getString(R.string.snack_good_night))
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(dateWithWeekday(today)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
        ) {
            // 第一層 hero：還沒完成第一次計時刷牙
            if (waitFirst) {
                val (morning, night) = T.suggestedTimes(d.profile)
                val clock = T.clockMin(now)
                val wait = { hm: String -> (T.parseHM(hm) - clock + 1440) % 1440 }
                val text = if (wait(morning) <= wait(night)) {
                    if (clock < T.parseHM(morning) && clock >= Records.dayStart(d)) stringResource(R.string.first_today_morning, morning)
                    else stringResource(R.string.first_tomorrow_morning, morning)
                } else stringResource(R.string.first_tonight, night)
                FirstBrushHero(text) { app.nav.navigate(BrushRoute(from = "oobe")) }
                Gap(24.dp)
            }

            // 第二層：刷牙（MD3 Expressive 分段清單，一組）
            SectionHeader(stringResource(R.string.brush_title))
            val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                items.forEachIndexed { k, it ->
                    val onAct: (() -> Unit)? = when (it.act) {
                        "backfill" -> ({ backfillStage = it.id })
                        "water" -> ({ bedStep = "water" })
                        "again" -> ({ app.nav.navigate(BrushRoute(again = true)) })
                        "early" -> ({ app.nav.navigate(BrushRoute(stage = "bedtime")) })
                        else -> null
                    }
                    StageRow(
                        item = it,
                        title = stringResource(stageLabel(it.id)),
                        shapes = ListItemDefaults.segmentedShapes(k, items.size),
                        colors = colors,
                        onAct = onAct,
                    ) {
                        if (it.start) {
                            Button({ app.nav.navigate(BrushRoute()) }) { Text(stringResource(R.string.btn_start_brush)) }
                        } else if (it.again) {
                            Button({ app.nav.navigate(BrushRoute(again = true)) }) { Text(stringResource(R.string.btn_again)) }
                        }
                    }
                }
            }

            // 第二層：甜饮和甜食（標題從卡片裡移到區段標題，不重複）
            Gap(24.dp)
            SectionHeader(stringResource(R.string.diet_title))
            DietCard(d, today, app)
        }
    }

    // ---------- 面板 ----------
    bedStep?.let { step ->
        BedtimeSheet(
            step = step,
            onWater = ::onWater,
            onLate = { late ->
                app.update { Records.answerLate(it, today, late, System.currentTimeMillis()) }
                bedStep = null
                snack(context.getString(if (late) R.string.snack_see_you_later else R.string.snack_good_night))
            },
            onClose = { bedStep = null },
        )
    }
    backfillStage?.let { stage ->
        BackfillSheet(
            label = stringResource(stageLabel(stage)),
            onConfirm = {
                val at = System.currentTimeMillis()
                val (_, r) = Records.backfill(d, stage, at)
                app.update { Records.backfill(it, stage, at).first }
                backfillStage = null
                if (r.ok && (stage == "bedtime" || stage == "late")) bedStep = "water"
            },
            onCancel = { backfillStage = null },
        )
    }
    if (bedStep == null && backfillStage == null && Records.needsRecall(d, today)) {
        RecallSheet { v -> app.update { Records.setNight(it, T.addDays(today, -1), v, "morning", System.currentTimeMillis()) } }
    }
}

/**
 * 首頁的 hero（第一層）：第一次刷牙。MD3 Card（primaryContainer、extraLarge 形狀），
 * 標題用 headlineSmall、時間用 bodyLarge，按鈕是 M3 Expressive 的 medium 按鈕（56dp）滿寬。
 */
@Composable
private fun FirstBrushHero(text: String, onBrush: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            Text(stringResource(R.string.first_brush_title), style = MaterialTheme.typography.headlineSmall)
            Gap(4.dp)
            Text(text, style = MaterialTheme.typography.bodyLarge)
            Gap(24.dp)
            val h = ButtonDefaults.MediumContainerHeight
            Button(
                onClick = onBrush,
                shapes = ButtonDefaults.shapesFor(h),
                modifier = Modifier.fillMaxWidth().heightIn(min = h),
                contentPadding = ButtonDefaults.contentPaddingFor(h),
            ) { Text(stringResource(R.string.btn_brush_now), style = ButtonDefaults.textStyleFor(h)) }
        }
    }
}

/**
 * 一個刷牙階段（MD3 Expressive SegmentedListItem）。
 * 核取方塊只顯示狀態（onClick＝null，一律 24dp），點擊交給整個清單項目——
 * 這樣不管有沒有動作，核取方塊都在同一個位置（左邊 16dp 標準內距），觸控範圍是整列（MD3 lists：至少 48×48dp）。
 * 原本核取方塊自己接點擊：有動作時多了 48dp 的觸控外框、沒動作時沒有，所以位置會跳（Prob01、Prob02）。
 */
@Composable
private fun StageRow(
    item: StageItem,
    title: String,
    shapes: ListItemShapes,
    colors: ListItemColors,
    onAct: (() -> Unit)?,
    trailing: @Composable () -> Unit,
) {
    val leading = @Composable { TriStateCheckbox(state = item.state, onClick = null, enabled = !item.disabled) }
    val supporting = @Composable { Text(stringResource(stageSub(item.id))) }
    val sem = Modifier.semantics {
        toggleableState = item.state
        if (onAct != null) role = Role.Checkbox
    }
    if (onAct != null) {
        SegmentedListItem(
            onClick = onAct,
            shapes = shapes,
            modifier = sem,
            leadingContent = leading,
            trailingContent = trailing,
            supportingContent = supporting,
            colors = colors,
        ) { Text(title) }
    } else {
        SegmentedListItem(
            shapes = shapes,
            modifier = sem,
            leadingContent = leading,
            trailingContent = trailing,
            supportingContent = supporting,
            colors = colors,
        ) { Text(title) }
    }
}
