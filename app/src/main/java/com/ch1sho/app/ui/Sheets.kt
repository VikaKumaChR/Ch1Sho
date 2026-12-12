@file:OptIn(ExperimentalMaterial3Api::class)

package com.ch1sho.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.rememberTimePickerState
import com.ch1sho.app.data.T
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ch1sho.app.R
import kotlinx.coroutines.delay

/** MD3 modal bottom sheet：內容左右 24dp、底部 24dp；可以拖動、點外面或返回手勢關閉（[locked] 時不能） */
@Composable
fun Sheet(onDismiss: () -> Unit, locked: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded), // 不停在半開
        confirmValueChange = { !locked || it != SheetValue.Hidden },
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !locked, shouldDismissOnClickOutside = !locked),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp), content = content)
    }
}

@Composable
fun SheetTitle(text: String) = Text(text, style = MaterialTheme.typography.titleLarge)

@Composable
fun BlockButton(text: String, onClick: () -> Unit, enabled: Boolean = true) =
    Button(onClick, Modifier.fillMaxWidth(), enabled = enabled) { Text(text) }

@Composable
fun BlockTonal(text: String, onClick: () -> Unit) = FilledTonalButton(onClick, Modifier.fillMaxWidth()) { Text(text) }

@Composable
fun BlockText(text: String, onClick: () -> Unit) = TextButton(onClick, Modifier.fillMaxWidth()) { Text(text) }

/**
 * 睡前刷完後的兩個問題（小程式 components/bedtime-sheet）：
 * 1. 到睡著前只喝白開水嗎？ 2. 確認只喝白開水之後，才問「今晚會熬夜嗎？」。step：water／eat（說了可能還會吃）／late
 */
@Composable
fun BedtimeSheet(step: String, onWater: (Boolean) -> Unit, onLate: (Boolean) -> Unit, onClose: () -> Unit) {
    Sheet(onClose) {
        when (step) {
            "water" -> {
                SheetTitle(stringResource(R.string.bed_water_title))
                Gap(24.dp)
                BlockButton(stringResource(R.string.bed_water_yes), { onWater(true) })
                Gap(8.dp)
                BlockTonal(stringResource(R.string.bed_water_maybe)) { onWater(false) }
            }
            "eat" -> {
                SheetTitle(stringResource(R.string.bed_eat_title))
                Gap(8.dp)
                Text(stringResource(R.string.bed_eat_body), style = MaterialTheme.typography.bodyLarge)
                Gap(16.dp)
                BlockTonal(stringResource(R.string.bed_eat_ok), onClose)
            }
            else -> {
                SheetTitle(stringResource(R.string.bed_late_title))
                Gap(24.dp)
                BlockTonal(stringResource(R.string.bed_late_yes)) { onLate(true) }
                Gap(8.dp)
                BlockTonal(stringResource(R.string.bed_late_no)) { onLate(false) }
            }
        }
    }
}

/** 補記：刷過牙但忘了記。確定要倒數 5 秒才能按，並勾「這次刷滿兩分鐘了」（小程式 components/backfill-sheet） */
@Composable
fun BackfillSheet(label: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    var left by remember { mutableIntStateOf(5) }
    var ok by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000)
            left -= 1
        }
    }
    Sheet(onCancel) {
        SheetTitle(stringResource(R.string.backfill_title, label))
        Gap(8.dp)
        Text(stringResource(R.string.backfill_body), style = MaterialTheme.typography.bodyLarge)
        Gap(8.dp)
        CheckRow(stringResource(R.string.backfill_check), ok) { ok = it }
        Gap(16.dp)
        BlockButton(
            if (left > 0) stringResource(R.string.backfill_confirm_wait, left) else stringResource(R.string.confirm),
            onConfirm,
            enabled = left <= 0 && ok,
        )
        Gap(8.dp)
        BlockText(stringResource(R.string.cancel), onCancel)
    }
}

/**
 * 表單裡的一行核取（開場 N2 的年齡、補記面板的確認）：官方 ListItem 的 checked 版本，整列都能點（觸控範圍整列）。
 * 核取方塊只顯示狀態（onCheckedChange＝null，一律 24dp），所以不需要再個別往左推。
 * 這不是容器裡的清單，左右內距 0，核取方塊和上面的文字左緣對齊；上下內距照 ListItemDefaults.ContentPadding。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val pad = ListItemDefaults.ContentPadding
    ListItem(
        checked = checked,
        onCheckedChange = onChange,
        leadingContent = { Checkbox(checked, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding()),
    ) { Text(text) }
}

/** 早上補問昨晚（成功指標需要）：不回答不會消失（小程式也沒有關閉的方式） */
@Composable
fun RecallSheet(onPick: (String) -> Unit) {
    Sheet({}, locked = true) {
        SheetTitle(stringResource(R.string.recall_title))
        Gap(8.dp)
        Text(stringResource(R.string.recall_question), style = MaterialTheme.typography.bodyLarge)
        Gap(16.dp)
        BlockButton(stringResource(R.string.recall_water), { onPick("water_only") })
        Gap(8.dp)
        BlockTonal(stringResource(R.string.recall_other)) { onPick("other") }
        Gap(8.dp)
        BlockText(stringResource(R.string.recall_unknown)) { onPick("unknown") }
    }
}

/** MD3 時間選擇器對話框（24 小時制；小程式用的是微信的 picker mode="time"）。value／回傳都是 HH:mm */
@Composable
fun TimeDialog(value: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val m = T.parseHM(value)
    val state = rememberTimePickerState(initialHour = m / 60, initialMinute = m % 60, is24Hour = true)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton({ onPick(T.fmtHM(state.hour * 60 + state.minute)) }) { Text(stringResource(R.string.confirm)) } },
        title = { TimePickerDialogDefaults.Title(TimePickerDisplayMode.Picker) },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) { TimePicker(state) }
}
