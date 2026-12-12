package com.ch1sho.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ch1sho.app.R

/**
 * 字型：霞鹜文楷 GB 的子集（tools/gen_fonts.py；SIL OFL 1.1，允許打包進 App）。
 * 和小程式一樣用 Regular（400）和 Medium（500）兩個字重；子集裡沒有的字，Android 會逐字改用系統字型。
 * 字級沿用 MD3 type scale（Compose Typography 的預設值），只換字型。
 */
val TkWenKai = FontFamily(
    Font(R.font.tk_wenkai_regular, FontWeight.Normal),
    Font(R.font.tk_wenkai_medium, FontWeight.Medium),
)

private fun TextStyle.tk() = copy(fontFamily = TkWenKai)

val TkTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.tk(),
        displayMedium = t.displayMedium.tk(),
        displaySmall = t.displaySmall.tk(),
        headlineLarge = t.headlineLarge.tk(),
        headlineMedium = t.headlineMedium.tk(),
        headlineSmall = t.headlineSmall.tk(),
        titleLarge = t.titleLarge.tk(),
        titleMedium = t.titleMedium.tk(),
        titleSmall = t.titleSmall.tk(),
        bodyLarge = t.bodyLarge.tk(),
        bodyMedium = t.bodyMedium.tk(),
        bodySmall = t.bodySmall.tk(),
        labelLarge = t.labelLarge.tk(),
        labelMedium = t.labelMedium.tk(),
        labelSmall = t.labelSmall.tk(),
        displayLargeEmphasized = t.displayLargeEmphasized.tk(),
        displayMediumEmphasized = t.displayMediumEmphasized.tk(),
        displaySmallEmphasized = t.displaySmallEmphasized.tk(),
        headlineLargeEmphasized = t.headlineLargeEmphasized.tk(),
        headlineMediumEmphasized = t.headlineMediumEmphasized.tk(),
        headlineSmallEmphasized = t.headlineSmallEmphasized.tk(),
        titleLargeEmphasized = t.titleLargeEmphasized.tk(),
        titleMediumEmphasized = t.titleMediumEmphasized.tk(),
        titleSmallEmphasized = t.titleSmallEmphasized.tk(),
        bodyLargeEmphasized = t.bodyLargeEmphasized.tk(),
        bodyMediumEmphasized = t.bodyMediumEmphasized.tk(),
        bodySmallEmphasized = t.bodySmallEmphasized.tk(),
        labelLargeEmphasized = t.labelLargeEmphasized.tk(),
        labelMediumEmphasized = t.labelMediumEmphasized.tk(),
        labelSmallEmphasized = t.labelSmallEmphasized.tk(),
    )
}
