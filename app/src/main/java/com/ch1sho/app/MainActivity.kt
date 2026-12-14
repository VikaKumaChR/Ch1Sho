package com.ch1sho.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ch1sho.app.data.Records
import com.ch1sho.app.ui.Ch1ShoRoot

/** 單一 Activity：邊到邊顯示（edge-to-edge），畫面都在 Compose 裡（ui/App.kt）。桌面上的入口是 manifest 裡的四個 alias（LauncherIcon.kt）。 */
class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) fromReminder(intent)
        setContent { Ch1ShoRoot(vm) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        fromReminder(intent)
    }

    /** 點了刷牙提醒的通知：交給畫面打開計時頁（Reminders.kt） */
    private fun fromReminder(intent: Intent?) {
        intent?.getStringExtra(Reminders.EXTRA_SLOT)?.let { vm.openBrush.value = it }
    }

    /** 離開齿守（回到桌面、切到別的 App）時，照連續記錄的天數換桌面圖示；旋轉螢幕不算離開 */
    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        val d = vm.data.value ?: return
        LauncherIcon.sync(this, Demo.streakDays(this) ?: Records.streak(d, System.currentTimeMillis()))
    }
}
