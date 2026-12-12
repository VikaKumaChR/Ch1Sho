@file:OptIn(ExperimentalMaterial3Api::class)

package com.ch1sho.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Assessment
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.Stages
import com.ch1sho.app.data.T
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.BlockTonal
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.Sheet
import com.ch1sho.app.ui.SheetTitle
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.ToothPlanet
import com.ch1sho.app.ui.dateWithWeekday
import com.ch1sho.app.ui.theme.StageSchemes
import com.ch1sho.app.ui.waterTopPx
import java.time.LocalDate

/**
 * 打卡日曆（小程式 pages/calendar）：每天用那天結束時的狀態色實心填滿日期（MD3 date picker 的 40dp 圓形），不加點、不放圖例；
 * 一週從週一開始（和背景水波的一週一致）。點開某天看各階段，刷牙時間直接寫在那一行；也看得到那天的甜飲和甜食和一句建議。
 * 日曆下面剩下的空間放牙齒星球（components/tooth-planet）。
 */
private val NIGHT_OPTIONS = listOf("water_only" to R.string.chip_done, "other" to R.string.chip_not, "unknown" to R.string.chip_unknown)

private fun nightText(intake: String?) = when (intake) {
    "water_only" -> R.string.night_done
    "other" -> R.string.night_other
    "unknown" -> R.string.night_unknown
    else -> R.string.night_none
}

@Composable
fun CalendarScreen(d: AppData, now: Long, app: AppActions) {
    val today = Records.today(d, now)
    val start = d.profile.startKey ?: today
    val todayDate = T.keyToDate(today)
    var ym by rememberSaveable { mutableIntStateOf(todayDate.year * 12 + todayDate.monthValue - 1) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val first = LocalDate.of(ym / 12, ym % 12 + 1, 1)
    val lead = (first.dayOfWeek.value + 6) % 7 // 週一＝0
    val daysIn = first.lengthOfMonth()
    val weekdays = stringResource(R.string.calendar_weekdays)
    val cs = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_calendar)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        Column(Modifier.padding(horizontal = 16.dp)) {
            // 月份切換：MD3 圖示按鈕
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.month_title, first.year, first.monthValue),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurfaceVariant,
                )
                IconButton({ ym -= 1 }) { Sym(R.drawable.ms_chevron_left, contentDescription = stringResource(R.string.prev_month)) }
                IconButton({ ym += 1 }) { Sym(R.drawable.ms_chevron_right, contentDescription = stringResource(R.string.next_month)) }
            }
            Row(Modifier.fillMaxWidth()) {
                weekdays.forEach { c ->
                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        Text(c.toString(), style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                    }
                }
            }
            val cells = lead + daysIn
            for (row in 0 until (cells + 6) / 7) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val i = row * 7 + col - lead + 1
                        Box(Modifier.weight(1f).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                            if (i in 1..daysIn) {
                                val key = first.withDayOfMonth(i).toString()
                                val inRange = key in start..today
                                DayCell(
                                    day = i,
                                    state = if (inRange) Records.themeState(Records.statusOf(d, key)) else 0,
                                    isToday = key == today,
                                    off = key > today,
                                    onClick = if (inRange) ({ open = key }) else null,
                                )
                            }
                        }
                    }
                }
            }
        }
        // 牙齒星球：日曆下面剩下的空間（不夠 120dp 就不放，最高 320dp）。水母牙齒要知道水面在哪裡
        val week = Records.weekLevel(d, now)
        val full = week >= 1f - 1e-6f
        var areaTop by remember { mutableFloatStateOf(0f) }
        var base by remember { mutableFloatStateOf(0f) }
        var rootH by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current.density
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp).onGloballyPositioned { c ->
                areaTop = c.positionInRoot().y
                rootH = c.findRootCoordinates().size.height.toFloat()
                base = rootH - (areaTop + c.size.height)
            },
        ) {
            val h = maxHeight - 16.dp
            if (h >= 120.dp && rootH > 0f) {
                val top = waterTopPx(week, full, rootH, base, density)
                ToothPlanet(
                    Modifier.fillMaxWidth().height(minOf(h, 320.dp)),
                    color = cs.primary,
                    water = week,
                    full = full,
                    waterTop = top?.minus(areaTop),
                    running = open == null,
                )
            }
        }
    }

    open?.let { key -> DaySheet(d, key, today, app) { open = null } }
}

/** MD3 date picker 的日期：40×40 全圓角、body-large。那天的狀態色實心填滿（顏色只當暗示）；今天還沒填色＝1dp primary 外框＋primary 字 */
@Composable
private fun DayCell(day: Int, state: Int, isToday: Boolean, off: Boolean, onClick: (() -> Unit)?) {
    val cs = MaterialTheme.colorScheme
    val fill = if (state > 0) StageSchemes.all[state] else null
    var m = Modifier.size(40.dp).clip(CircleShape)
    if (fill != null) m = m.background(fill.primary)
    else if (isToday) m = m.border(BorderStroke(1.dp, cs.primary), CircleShape)
    if (off) m = m.alpha(0.38f)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m, contentAlignment = Alignment.Center) {
        Text(
            day.toString(),
            style = MaterialTheme.typography.bodyLarge,
            color = fill?.onPrimary ?: if (isToday) cs.primary else cs.onSurface,
        )
    }
}

@Composable
private fun DaySheet(d: AppData, key: String, today: String, app: AppActions, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val st = Records.statusOf(d, key)
    val night = d.nights[key]
    val brushes = Records.day(d, key).brushes
    val canEdit = Records.canEditNight(key, today) && st.bedtime
    val sc = Records.sugarCounts(d, key)
    val note = Assessment.dayDietNote(sc, night?.intake == "other" && night.source == "sugar")

    @Composable
    fun noteFor(stage: String): String {
        val b = brushes.firstOrNull { it.ok && it.stage == stage } ?: return ""
        return if (b.backfill) stringResource(R.string.note_backfill) else T.fmtHM(T.clockMin(b.at))
    }

    Sheet(onClose) {
        SheetTitle(dateWithWeekday(key))
        Gap(12.dp)
        val rows = Stages.ALL.map { it to st.has(it) } + (if (st.late) listOf("late" to st.lateDone) else emptyList())
        rows.forEach { (stage, done) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Sym(
                    if (done) R.drawable.ms_check_circle_fill1 else R.drawable.ms_circle,
                    Modifier.padding(end = 16.dp),
                    tint = if (done) cs.primary else cs.onSurfaceVariant,
                )
                Text(stringResource(stageLabel(stage)), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                val n = noteFor(stage)
                if (n.isNotEmpty()) Text(n, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }
        Gap(12.dp)
        Text(
            if (canEdit) stringResource(R.string.night_label)
            else stringResource(R.string.night_label_value, stringResource(nightText(night?.intake))),
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurfaceVariant,
        )
        if (canEdit) {
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NIGHT_OPTIONS.forEach { (v, label) ->
                    val on = night?.intake == v
                    FilterChip(
                        selected = on,
                        onClick = { app.update { Records.setNight(it, key, v, "calendar", System.currentTimeMillis()) } },
                        label = { Text(stringResource(label)) },
                        leadingIcon = if (on) ({ Sym(R.drawable.ms_check, Modifier.size(FilterChipDefaults.IconSize)) }) else null,
                    )
                }
            }
        }
        // 那天的甜飲和甜食：中性的計數＋一句建議（說原因，不說等級；不用顏色、勾叉）
        Gap(12.dp)
        Text(
            stringResource(
                R.string.sugar_label_value,
                if (sc.drink > 0 || sc.sweet > 0) stringResource(R.string.sugar_day, sc.drink, sc.sweet) else stringResource(R.string.sugar_day_none),
            ),
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurfaceVariant,
        )
        if (note != null) Text(stringResource(note), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
        Gap(16.dp)
        BlockTonal(stringResource(R.string.close), onClose)
    }
}
