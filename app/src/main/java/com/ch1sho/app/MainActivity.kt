package com.ch1sho.app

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
        setContent { Ch1ShoRoot(vm) }
    }

    /** 離開齿守（回到桌面、切到別的 App）時，照連續記錄的天數換桌面圖示；旋轉螢幕不算離開 */
    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        val d = vm.data.value ?: return
        LauncherIcon.sync(this, Demo.streakDays(this) ?: Records.streak(d, System.currentTimeMillis()))
    }
}
