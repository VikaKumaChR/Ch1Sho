@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.ch1sho.app.ui.screens

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Metric
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.T
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.DecoratedCard
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.monthDay
import java.util.Locale

/**
 * 2 週回顧（小程式 pages/review）：一週一張卡，三個數字上下對齊，方便和另一週比；第 14 天過完才顯示結果。
 * 從「我的」進來。這一頁是第二層的頁面，不放一週進度的水波（docs/DEVELOPMENT.md「水波的使用範圍」）。
 * 须知卡照「卡片裝飾規格」：前置 info＋左下徽章；三個數字列有引導圖示。
 */
private fun one(x: Double) = String.format(Locale.ROOT, "%.1f", x)

@Composable
private fun compare(diff: Int, unit: Int): String = when {
    diff > 0 -> stringResource(R.string.cmp_more, diff, stringResource(unit))
    diff < 0 -> stringResource(R.string.cmp_less, -diff, stringResource(unit))
    else -> stringResource(R.string.cmp_same)
}

@Composable
private fun resultLines(s: Metric.Review): List<String> {
    val b = stringResource(if (s.brushOk) R.string.review_brush_ok else R.string.review_brush_not, one(s.w2.perDay))
    val sg = if (s.w1.sugar == 0 && s.w2.sugar == 0) stringResource(R.string.review_sugar_none)
    else stringResource(R.string.review_sugar, s.w2.sugar, compare(s.sugarDiff, R.string.cmp_unit_times))
    val n = when {
        s.nightOk -> stringResource(R.string.review_night_ok, s.w2.yes, s.nightDiff)
        s.nightMaintain -> stringResource(R.string.review_night_keep, s.w1.yes, s.w2.yes)
        else -> stringResource(R.string.review_night, s.w2.yes, compare(s.nightDiff, R.string.cmp_unit_nights))
    }
    return listOf(b, sg, n)
}

@Composable
fun ReviewScreen(d: AppData, now: Long, app: AppActions) {
    val cs = MaterialTheme.colorScheme
    val today = Records.today(d, now)
    val start = d.profile.startKey ?: today
    val s = Metric.review(d, now)
    val goal = stringResource(R.string.review_goal)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.me_review)) },
            navigationIcon = {
                IconButton({ app.nav.popBackStack() }) { Sym(R.drawable.ms_arrow_back, contentDescription = stringResource(R.string.back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.review_since, monthDay(start), s.dayNo), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            // 须知：前置 info＝「這是說明」；右下的類別圖示 compare_arrows＝「比較兩週」（兩個圖示講的不是同一件事）
            DecoratedCard(Modifier.padding(top = 4.dp), leading = R.drawable.ms_info, mark = MaterialShapes.Flower to R.drawable.ms_compare_arrows) {
                Text(stringResource(R.string.review_intro), style = MaterialTheme.typography.bodyMedium)
                Gap(4.dp)
                Text(stringResource(R.string.review_intro_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            listOf(s.w1, s.w2).forEachIndexed { i, w ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.review_week, i + 1, i * 7 + 1, i * 7 + 7), style = MaterialTheme.typography.titleMedium)
                        if (w.days > 0) {
                            Stat(R.drawable.ms_dentistry, stringResource(R.string.stat_brush), one(w.perDay), stringResource(R.string.unit_times))
                            Stat(R.drawable.ms_cake, stringResource(R.string.stat_sugar), w.sugar.toString(), stringResource(R.string.unit_times))
                            Stat(R.drawable.ms_water_drop, stringResource(R.string.stat_water), w.yes.toString(), stringResource(R.string.unit_nights))
                            Text(
                                stringResource(R.string.review_passed, w.days) +
                                    (if (w.unrecorded > 0) stringResource(R.string.review_unrecorded, w.unrecorded) else ""),
                                Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                stringResource(R.string.review_from, monthDay(T.addDays(start, i * 7))),
                                Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (s.finished) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.primaryContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        resultLines(s).forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                        Text(goal, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                Text(stringResource(R.string.review_goal_pending, goal), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Stat(@DrawableRes icon: Int, label: String, value: String, unit: String) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        // 引導圖示（MD3 lists 的 leading icon：24dp、和文字之間 16dp）；兩週的卡片用同一組，方便上下對照
        Sym(icon, Modifier.padding(end = 16.dp).size(24.dp), tint = cs.onSurfaceVariant)
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            buildAnnotatedString {
                withStyle(MaterialTheme.typography.titleLarge.toSpanStyle().copy(color = cs.primary)) { append(value) }
                withStyle(MaterialTheme.typography.bodyMedium.toSpanStyle().copy(color = cs.onSurfaceVariant)) { append(unit) }
            },
        )
    }
}
