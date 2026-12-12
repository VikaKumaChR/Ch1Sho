package com.ch1sho.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ch1sho.app.data.AppData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 整個 App 共用一份資料（單一 Activity）。畫面只讀 [data]，改資料都經過 [update]（規則是 data/ 裡的純函式）。
 * data 是 null＝還在讀檔（只會在啟動的一瞬間）。
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as Ch1ShoApp).repo

    val data: StateFlow<AppData?> = repo.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun update(f: (AppData) -> AppData) {
        viewModelScope.launch { repo.update(f) }
    }

    /** 初始化並刪除所有資料，完成後回呼（回到開場） */
    fun deleteAll(done: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAll()
            Demo.clear(getApplication()) // 測試版的桌面圖示開關；桌面圖示在離開齿守時跟著回到預設
            done()
        }
    }
}
