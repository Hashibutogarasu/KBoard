package com.karasu256.kboard.ui.activities

import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.ThemeSettingsScreen

class ThemeSettingsActivity : BaseActivity() {
    @Composable
    override fun Content() {
        ThemeSettingsScreen(onBack = ::finish)
    }
}
