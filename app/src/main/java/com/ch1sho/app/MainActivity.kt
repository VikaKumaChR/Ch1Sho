package com.ch1sho.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ch1sho.app.ui.Ch1ShoRoot

/** 單一 Activity：邊到邊顯示（edge-to-edge），畫面都在 Compose 裡（ui/App.kt） */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { Ch1ShoRoot(viewModel<AppViewModel>()) }
    }
}
