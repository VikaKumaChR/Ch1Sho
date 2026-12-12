package com.ch1sho.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.SugarEntry
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.BlockButton
import com.ch1sho.app.ui.BlockText
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.LocalSnackbar
import com.ch1sho.app.ui.Sheet
import com.ch1sho.app.ui.SheetTitle
import com.ch1sho.app.ui.Sym
import kotlinx.coroutines.launch

/**
 * 飲食記錄（小程式 pages/home 的「甜饮和甜食」）：甜飲、甜食各點一下就記一筆，snackbar 可以撤銷。
 * 中性的計數，不用顏色或勾叉表示好壞。睡前刷完牙之後才記的，那一晚記成「沒做到」（規則在 data/Rules.kt addSugar）。
 * 第一次記之前說明一次為什麼要記（同意已經在開場 N2 一起取得，不再問第二次）。
 */
@Composable
fun DietCard(d: AppData, today: String, app: AppActions) {
    val sugar = Records.sugarCounts(d, today)
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pending by remember { mutableStateOf<String?>(null) }

    fun log(t: String) {
        val at = System.currentTimeMillis()
        val (_, logged) = Records.addSugar(d, t, at)
        app.update { Records.addSugar(it, t, at).first }
        val (key, entry: SugarEntry) = logged
        val text = when {
            entry.afterBrush -> context.getString(R.string.snack_logged_after_brush)
            t == "sweet" -> context.getString(R.string.snack_logged_sweet)
            else -> context.getString(R.string.snack_logged_drink)
        }
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(text, context.getString(R.string.action_undo), duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) app.update { Records.removeSugar(it, key, entry) }
        }
    }

    // 標題「甜饮和甜食」是首頁的區段標題（不在卡片裡重複）；容器和刷牙那一組一樣：surfaceContainer、16dp 圓角（shapes.large）
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                if (sugar.drink + sugar.sweet > 0) stringResource(R.string.diet_today, sugar.drink, sugar.sweet) else stringResource(R.string.diet_today_none),
                style = MaterialTheme.typography.bodyLarge,
            )
            Gap(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("drink" to (R.drawable.ms_local_cafe to R.string.btn_log_drink), "sweet" to (R.drawable.ms_cake to R.string.btn_log_sweet)).forEach { (t, res) ->
                    FilledTonalButton(
                        onClick = { if (Records.sugarIntroSeen(d)) log(t) else pending = t },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Sym(res.first, Modifier.size(ButtonDefaults.IconSize))
                        Text(stringResource(res.second), Modifier.padding(start = ButtonDefaults.IconSpacing))
                    }
                }
            }
        }
    }

    pending?.let { t ->
        Sheet({ pending = null }) {
            SheetTitle(stringResource(R.string.sugar_intro_title))
            Gap(8.dp)
            Text(stringResource(R.string.sugar_intro_body), style = MaterialTheme.typography.bodyLarge)
            // 開場沒同意過問卷的人（選了不想回答），多一句「只存在這台手機」
            if (d.profile.consent?.questionnaire != true) {
                Gap(8.dp)
                Text(stringResource(R.string.sugar_intro_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Gap(16.dp)
            BlockButton(stringResource(R.string.sugar_intro_ok), {
                app.update { it.copy(sugarIntro = System.currentTimeMillis()) }
                pending = null
                log(t)
            })
            Gap(8.dp)
            BlockText(stringResource(R.string.sugar_intro_cancel)) { pending = null }
        }
    }
}
