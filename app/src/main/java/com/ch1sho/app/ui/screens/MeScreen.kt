@file:OptIn(ExperimentalMaterial3Api::class)

package com.ch1sho.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ch1sho.app.Reminders
import com.ch1sho.app.data.Remind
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
import com.ch1sho.app.ui.SectionHeader
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.TimeDialog

/**
 * 我的（小程式 pages/me）：卡冊入口、提醒、作息、2 週回顧、調整牙齒衛生狀況、資料（初始化並刪除所有資料）。
 * 不放背景水波（小程式第四輪）。
 * 提醒（docs/DEVELOPMENT.md「刷牙提醒」）：早上、睡前各一個開關，時間照作息算，不能另外設（小程式的時間 picker 不搬）。
 * 系統不讓發通知時開關顯示關；打開時 Android 13 起先跳系統的通知權限，系統不再跳出（之前拒絕過）就帶到系統的通知設定。
 */
@Composable
fun MeScreen(d: AppData, now: Long, app: AppActions) {
    val cs = MaterialTheme.colorScheme
    val wake = d.profile.wake ?: T.DEFAULT_WAKE
    val bed = d.profile.bed ?: T.DEFAULT_BED
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val clear = ListItemDefaults.colors(containerColor = Color.Transparent, selectedContainerColor = Color.Transparent)
    val context = LocalContext.current
    val remind = d.profile.remind ?: Remind()
    // 系統允不允許發通知：回到這一頁時重新看（可能剛從系統設定回來）
    var allowed by remember { mutableStateOf(Reminders.notificationsAllowed(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = Reminders.notificationsAllowed(context)
        onPauseOrDispose { }
    }
    var asking by remember { mutableStateOf<String?>(null) }
    var askedAt by remember { mutableLongStateOf(0L) }
    fun setRemind(slot: String, on: Boolean) =
        app.update { it.copy(profile = it.profile.copy(remind = (it.profile.remind ?: Remind()).with(slot, on))) }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        val slot = asking ?: return@rememberLauncherForActivityResult
        asking = null
        allowed = Reminders.notificationsAllowed(context)
        when {
            ok -> setRemind(slot, true)
            // 系統沒有跳出詢問就回來了（之前拒絕過，系統不再問）：帶到系統的通知設定
            SystemClock.elapsedRealtime() - askedAt < NO_DIALOG_MS -> {
                setRemind(slot, true)
                openNotificationSettings(context)
            }
        }
    }
    fun toggle(slot: String, on: Boolean) {
        when {
            !on -> setRemind(slot, false)
            allowed -> setRemind(slot, true)
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED -> {
                asking = slot
                askedAt = SystemClock.elapsedRealtime()
                askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> { // 使用者在系統設定把齿守的通知關了
                setRemind(slot, true)
                openNotificationSettings(context)
            }
        }
    }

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
                SectionHeader(stringResource(R.string.me_remind))
                Card(Modifier.fillMaxWidth()) {
                    Reminders.SLOTS.forEachIndexed { i, slot ->
                        if (i > 0) HorizontalDivider()
                        val on = remind.on(slot) && allowed
                        // MD3 可切換的清單項目：整列都能點，開關只顯示狀態
                        ListItem(
                            checked = on,
                            onCheckedChange = { toggle(slot, it) },
                            supportingContent = { Text(Reminders.time(d, slot)) },
                            trailingContent = { Switch(on, onCheckedChange = null) },
                            colors = clear,
                        ) { Text(stringResource(if (slot == "bedtime") R.string.remind_bedtime else R.string.remind_morning)) }
                    }
                }
            }

            Column {
                SectionHeader(stringResource(R.string.me_rhythm))
                Card(Modifier.fillMaxWidth()) {
                    TimeRow(stringResource(R.string.wake), wake, "wake")
                    HorizontalDivider()
                    TimeRow(stringResource(R.string.bed), bed, "bed")
                }
                Text(
                    stringResource(R.string.me_rhythm_note),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }

            Card(Modifier.fillMaxWidth()) {
                NavRow(stringResource(R.string.me_review), null) { app.nav.navigate(ReviewRoute) }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                NavRow(stringResource(R.string.me_adjust), stringResource(R.string.me_adjust_sub)) { app.nav.navigate(OobeRoute(adjust = true)) }
            }

            Column {
                SectionHeader(stringResource(R.string.me_data))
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

/** 申請通知權限時，系統沒跳出詢問就直接回來的時間（之前拒絕過，系統不再問） */
private const val NO_DIALOG_MS = 500L

/** 系統設定裡齿守的通知頁（Android 8 以下沒有這一頁，改開 App 資訊） */
private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
