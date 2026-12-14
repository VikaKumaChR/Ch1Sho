package com.ch1sho.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.Stages
import com.ch1sho.app.data.T
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * 刷牙提醒（docs/DEVELOPMENT.md「刷牙提醒」）：本機鬧鐘（AlarmManager）＋通知，不連網、不用推送服務。
 * - 早上＝起床後 15 分鐘、睡前＝入睡前 30 分鐘（T.suggestedTimes，跟著作息）；只有 [com.ch1sho.app.data.Remind] 開著的那個時段才排。
 * - 每次只排下一次（今天的時間過了就排明天）；到點時 [ReminderReceiver] 看那個時段今天刷了沒有，沒刷才發，再排下一次。
 * - 系統允許精確鬧鐘才用精確的；不允許時用一般的（官方文件：Android 12 起一小時內發出，省電、休眠時可能更晚）。兩種都能在休眠（Doze）時發。
 * - 重開機、改時間或時區、App 更新、精確鬧鐘權限改變：[ReminderReceiver] 重新排。
 * 資料一有變動（AppViewModel）也會重排一次：改作息、開關提醒、刷完牙（收掉那個時段的通知）都會跟著。
 */
object Reminders {
    val SLOTS = listOf("morning", "bedtime")
    private const val CHANNEL = "brush_reminder"
    const val EXTRA_SLOT = "com.ch1sho.app.REMIND_SLOT"
    private const val ACTION_FIRE = "com.ch1sho.app.REMIND_FIRE"

    private fun id(slot: String) = if (slot == "bedtime") 2 else 1

    /** 這個時段的提醒時間（HH:mm） */
    fun time(d: AppData, slot: String): String = T.suggestedTimes(d.profile).let { if (slot == "bedtime") it.second else it.first }

    /** 下一次提醒的時間：今天的那個鐘點還沒到就是今天，到了就是明天 */
    fun nextAt(hm: String, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val t = LocalTime.of(T.parseHM(hm) / 60, T.parseHM(hm) % 60)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val at = today.atTime(t).atZone(zone).toInstant().toEpochMilli()
        return if (at > now) at else today.plusDays(1).atTime(t).atZone(zone).toInstant().toEpochMilli()
    }

    /** 系統允許發通知嗎（Android 13 起的通知權限，或使用者在系統設定把通知關了） */
    fun notificationsAllowed(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    private fun fireIntent(context: Context, slot: String): PendingIntent = PendingIntent.getBroadcast(
        context, id(slot),
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_SLOT, slot),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** 照資料重排：開著的時段排下一次，關著的取消；今天已經刷過的時段，通知欄裡的提醒收掉 */
    fun sync(context: Context, d: AppData, now: Long = System.currentTimeMillis()) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val st = Records.statusOf(d, Records.today(d, now))
        for (slot in SLOTS) {
            val pi = fireIntent(context, slot)
            if (d.profile.remind?.on(slot) == true) {
                ensureChannel(context)
                val at = nextAt(time(d, slot), now)
                val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else am.cancel(pi)
            if (st.has(slot) || d.profile.remind?.on(slot) != true) NotificationManagerCompat.from(context).cancel(id(slot))
        }
    }

    /** 初始化並刪除所有資料：取消已排的提醒、收掉通知 */
    fun cancelAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        SLOTS.forEach { slot ->
            am?.cancel(fireIntent(context, slot))
            NotificationManagerCompat.from(context).cancel(id(slot))
        }
    }

    /** 到點：開著、今天那個時段還沒刷、現在還在那個時段裡，才發 */
    fun shouldPost(d: AppData, slot: String, now: Long): Boolean {
        if (d.profile.remind?.on(slot) != true) return false
        if (!(d.oobe.done || d.oobe.waitFirstBrush)) return false
        if (Stages.stageAt(now, d.profile) != slot) return false
        return !Records.statusOf(d, Records.today(d, now)).has(slot)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val ch = NotificationChannel(CHANNEL, context.getString(R.string.remind_channel), NotificationManager.IMPORTANCE_DEFAULT)
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
    }

    fun post(context: Context, d: AppData, slot: String, now: Long) {
        if (!notificationsAllowed(context)) return
        ensureChannel(context)
        // 點了直接開計時頁（MainActivity 收到 EXTRA_SLOT → 計時頁倒數 3 秒自動開始）
        val open = PendingIntent.getActivity(
            context, id(slot),
            Intent(Intent.ACTION_MAIN)
                .setComponent(LauncherIcon.current(context))
                .putExtra(EXTRA_SLOT, slot)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = context.getString(if (slot == "bedtime") R.string.stage_bedtime else R.string.stage_morning)
        val text = context.getString(if (slot == "bedtime") R.string.remind_text_bedtime else R.string.remind_text_morning)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ms_dentistry)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            // 那個時段過了就自動收掉（早上到午間開始、睡前到一天結束）
            .setTimeoutAfter(Stages.minutesLeft(slot, now, d.profile) * 60_000L)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id(slot), n)
        } catch (_: SecurityException) {
            // 權限在檢查之後被收回：這次不發
        }
    }
}

/**
 * 提醒的鬧鐘到點、重開機、改時間或時區、App 更新、精確鬧鐘權限改變：讀資料，該發就發，再照資料重排。
 * 不連網；只讀本機的 DataStore（和畫面同一份，Ch1ShoApp.repo）。
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as Ch1ShoApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val d = app.repo.data.first()
                val now = System.currentTimeMillis()
                val slot = intent.getStringExtra(Reminders.EXTRA_SLOT)
                if (slot != null && Reminders.shouldPost(d, slot, now)) Reminders.post(app, d, slot, now)
                Reminders.sync(app, d, now)
            } finally {
                pending.finish()
            }
        }
    }
}
