package com.ch1sho.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * 刷牙計時的震動（docs/DEVELOPMENT.md「刷牙計時 → 震動」）：刷牙時多半不看螢幕，換區和刷滿要靠震動才收得到。
 * - 換區（0:30、1:00、1:30）：兩下短震；刷滿兩分鐘：一下長一點的震。一次計時最多 4 次，不會比每 30 秒一次更頻繁。
 * - 照系統的設定：通知類的震動（USAGE_NOTIFICATION），系統的「通知震動」關掉或調低時跟著；靜音模式不震；沒有震動馬達不震。
 */
class BrushHaptics(context: Context) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    private val audio: AudioManager? = context.getSystemService(AudioManager::class.java)

    fun zoneChanged() = play(ZONE)

    fun done() = play(DONE)

    private fun play(timings: LongArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (audio?.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        when {
            Build.VERSION.SDK_INT >= 33 -> v.vibrate(
                VibrationEffect.createWaveform(timings, -1),
                VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_NOTIFICATION).build(),
            )
            Build.VERSION.SDK_INT >= 26 -> @Suppress("DEPRECATION") v.vibrate(VibrationEffect.createWaveform(timings, -1), NOTIFICATION_AUDIO)
            else -> @Suppress("DEPRECATION") v.vibrate(timings, -1, NOTIFICATION_AUDIO)
        }
    }

    private companion object {
        /** 等待、震、停、震（毫秒） */
        val ZONE = longArrayOf(0, 60, 100, 60)
        val DONE = longArrayOf(0, 300)
        val NOTIFICATION_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
