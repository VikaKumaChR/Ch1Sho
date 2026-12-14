package com.ch1sho.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * 桌面圖示跟著連續記錄的天數換（Records.streak）：7 天升天、14 天升入宇宙、30 天牙齒星球；斷了就回到預設。
 *
 * Android 只能靠 activity-alias 換桌面圖示：manifest 裡四個 alias 都指向 MainActivity，各自帶一組圖示，
 * 同一時間只開一個。預設圖示的 alias 在 manifest 裡是開的，其他三個是關的；回到預設時全部設回 manifest 的狀態。
 *
 * 只在離開齿守的時候換（MainActivity.onStop）：在前景換，有些桌面會把 App 關掉或讓畫面閃一下。
 * 所以圖示換的時間點＝這次離開齿守的時候；沒打開齿守的日子，圖示不會自己變（沒有背景工作）。
 */
object LauncherIcon {
    enum class Stage(val alias: String, val fromDays: Int) {
        DEFAULT("IconDefault", 0),
        SKY("IconSky", 7),
        SPACE("IconSpace", 14),
        PLANET("IconPlanet", 30),
    }

    fun stageFor(days: Int): Stage = Stage.entries.last { days >= it.fromDays }

    /** alias 名稱跟 MainActivity 同一個 package（manifest 的 namespace），不一定等於 applicationId */
    private fun component(context: Context, s: Stage) =
        ComponentName(context.packageName, MainActivity::class.java.name.substringBeforeLast('.') + "." + s.alias)

    private fun isOn(context: Context, s: Stage) = when (context.packageManager.getComponentEnabledSetting(component(context, s))) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> s == Stage.DEFAULT
        else -> false
    }

    /** 現在桌面上的那個入口（點提醒通知用它打開，和從桌面打開的是同一個，不會疊出第二個齿守） */
    fun current(context: Context): ComponentName =
        component(context, Stage.entries.firstOrNull { isOn(context, it) } ?: Stage.DEFAULT)

    fun sync(context: Context, days: Int) {
        val target = stageFor(days)
        val pm = context.packageManager
        fun isOn(s: Stage) = isOn(context, s)
        if (Stage.entries.all { isOn(it) == (it == target) }) return
        // 先開新的、再關舊的：任何時候桌面上都至少有一個入口
        val on = if (target == Stage.DEFAULT) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        pm.setComponentEnabledSetting(component(context, target), on, PackageManager.DONT_KILL_APP)
        Stage.entries.filter { it != target }.forEach {
            val off = if (it == Stage.DEFAULT) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            pm.setComponentEnabledSetting(component(context, it), off, PackageManager.DONT_KILL_APP)
        }
    }
}
