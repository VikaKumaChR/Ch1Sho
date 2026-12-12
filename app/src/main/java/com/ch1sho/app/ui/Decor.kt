package com.ch1sho.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * 區段標題（首頁、我的共用）：titleSmall、primary，左邊 16dp。
 * 首頁和「我的」的區段用同一個樣式，同一層的東西長得一樣（MD3 spacing：Similar elements should have the same spacing and sizing）。
 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)
