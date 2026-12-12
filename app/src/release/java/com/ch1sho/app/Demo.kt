package com.ch1sho.app

import android.content.Context
import androidx.compose.runtime.Composable

/** 正式版沒有測試用的開關（測試版的實作在 app/src/debug） */
object Demo {
    fun streakDays(c: Context): Int? = null

    fun clear(c: Context) {}

    @Composable
    fun Panel(realDays: Int) {}
}
