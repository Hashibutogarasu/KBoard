package com.karasu256.kboard.ui.activities

import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.AdvancedSettingsScreen

class AdvancedSettingsActivity : BaseActivity() {
    @Composable
    override fun Content() {
        AdvancedSettingsScreen(onBack = ::finish)
    }
}
