package com.ch1sho.app

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * 只在測試版（debug）：假裝已經連續記錄了幾天，用來驗收桌面圖示的四個階段，不改任何紀錄。
 * 正式版（release）的同名物件什麼都不做（app/src/release）。
 * 設定存在自己的 SharedPreferences（demo.xml），「初始化并删除所有数据」也會清掉。
 */
object Demo {
    private val OPTIONS = listOf(null, 7, 14, 30)

    private fun prefs(c: Context) = c.getSharedPreferences("demo", Context.MODE_PRIVATE)

    /** 假裝的連續天數；null＝照實際的紀錄 */
    fun streakDays(c: Context): Int? = prefs(c).getInt("days", -1).takeIf { it >= 0 }

    fun set(c: Context, days: Int?) = prefs(c).edit().apply { if (days == null) remove("days") else putInt("days", days) }.apply()

    fun clear(c: Context) = set(c, null)

    /** 「我的」最下面的測試卡片（MD3 分段按鈕：單選） */
    @Composable
    fun Panel(realDays: Int) {
        val context = LocalContext.current
        var days by remember { mutableStateOf(streakDays(context)) }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.demo_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.demo_body, realDays),
                    Modifier.padding(top = 4.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    OPTIONS.forEachIndexed { i, v ->
                        SegmentedButton(
                            selected = days == v,
                            onClick = {
                                days = v
                                set(context, v)
                            },
                            shape = SegmentedButtonDefaults.itemShape(i, OPTIONS.size),
                        ) { Text(if (v == null) stringResource(R.string.demo_real) else stringResource(R.string.demo_days, v)) }
                    }
                }
            }
        }
    }
}
