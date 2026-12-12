@file:OptIn(ExperimentalMaterial3Api::class)

package com.ch1sho.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ch1sho.app.Demo
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Collection
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.T
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.CardsRoute
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.OobeRoute
import com.ch1sho.app.ui.ReviewRoute
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.TimeDialog

/**
 * 我的（小程式 pages/me）：卡冊入口、作息、2 週回顧、調整牙齒衛生狀況、資料（初始化並刪除所有資料）。
 * 不放背景水波（小程式第四輪）。小程式的「提醒」一節在 Android 沒有對應（待確認），不放。
 */
@Composable
fun MeScreen(d: AppData, now: Long, app: AppActions) {
    val cs = MaterialTheme.colorScheme
    val wake = d.profile.wake ?: T.DEFAULT_WAKE
    val bed = d.profile.bed ?: T.DEFAULT_BED
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val clear = ListItemDefaults.colors(containerColor = Color.Transparent)

    @Composable
    fun Head(text: String) = Text(
        text,
        Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = cs.primary,
    )

    @Composable
    fun NavRow(title: String, sub: String?, onClick: () -> Unit) = ListItem(
        onClick = onClick,
        supportingContent = sub?.let { { Text(it) } },
        trailingContent = { Sym(R.drawable.ms_chevron_right) },
        colors = clear,
    ) { Text(title) }

    @Composable
    fun TimeRow(label: String, value: String, key: String) = ListItem(
        onClick = { picking = key },
        trailingContent = { Text(value, style = MaterialTheme.typography.titleMedium, color = cs.primary) },
        colors = clear,
    ) { Text(label) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_me)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 卡冊
            Card(Modifier.fillMaxWidth()) {
                NavRow(
                    stringResource(R.string.cards_title),
                    stringResource(R.string.me_cards_count, Collection.collected(d, now).size, Collection.TOTAL),
                ) { app.nav.navigate(CardsRoute) }
            }

            Column {
                Head(stringResource(R.string.me_rhythm))
                Card(Modifier.fillMaxWidth()) {
                    TimeRow(stringResource(R.string.wake), wake, "wake")
                    HorizontalDivider()
                    TimeRow(stringResource(R.string.bed), bed, "bed")
                }
            }

            Card(Modifier.fillMaxWidth()) {
                NavRow(stringResource(R.string.me_review), null) { app.nav.navigate(ReviewRoute) }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                NavRow(stringResource(R.string.me_adjust), stringResource(R.string.me_adjust_sub)) { app.nav.navigate(OobeRoute(adjust = true)) }
            }

            Column {
                Head(stringResource(R.string.me_data))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.me_data_body), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.me_data_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Gap(12.dp)
                        OutlinedButton({ confirmDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.me_delete)) }
                    }
                }
            }

            Demo.Panel(Records.streak(d, now)) // 只在測試版出現（正式版是空的）

            Text(
                stringResource(R.string.me_footer),
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    picking?.let { k ->
        TimeDialog(
            value = if (k == "wake") wake else bed,
            onPick = { v ->
                picking = null
                app.update { it.copy(profile = if (k == "wake") it.profile.copy(wake = v) else it.profile.copy(bed = v)) }
            },
            onDismiss = { picking = null },
        )
    }

    // 初始化和刪除所有資料是同一個動作：刪掉這台手機上的資料，再從開場重新開始
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    app.vm.deleteAll {
                        app.nav.navigate(OobeRoute()) { popUpTo(0) { inclusive = true } }
                    }
                }) { Text(stringResource(R.string.delete_confirm)) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.delete_cancel)) } },
        )
    }
}
