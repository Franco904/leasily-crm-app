package com.fstengineering.leasilycrm.core.presentation.composables

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonSkippableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Pinta a status bar e a navigation bar da Activity a cada recomposição do chamador. Sem Activity
 * (ex.: preview), não pinta.
 */
@NonSkippableComposable
@Composable
fun SystemBarsTheme(statusBar: Color, navigationBar: Color) {
    val window = LocalActivity.current?.window

    @Suppress("DEPRECATION")
    SideEffect {
        window?.statusBarColor = statusBar.toArgb()
        window?.navigationBarColor = navigationBar.toArgb()
    }
}
