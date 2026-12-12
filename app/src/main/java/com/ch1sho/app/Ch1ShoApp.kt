package com.ch1sho.app

import android.app.Application
import com.ch1sho.app.data.Repo

/** 只放資料的入口；沒有任何第三方 SDK 要初始化（不收集、不上傳）。 */
class Ch1ShoApp : Application() {
    val repo: Repo by lazy { Repo(this) }
}
