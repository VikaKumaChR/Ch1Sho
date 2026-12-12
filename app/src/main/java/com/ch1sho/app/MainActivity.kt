package com.ch1sho.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.ch1sho.app.ui.theme.Ch1ShoTheme
import com.ch1sho.app.ui.theme.StageSchemes

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            Ch1ShoTheme(StageSchemes.S0) {
                Text(getString(R.string.app_name), style = MaterialTheme.typography.displaySmall)
            }
        }
    }
}
