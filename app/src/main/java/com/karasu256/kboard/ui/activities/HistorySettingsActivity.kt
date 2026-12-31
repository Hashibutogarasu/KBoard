package com.karasu256.kboard.ui.activities

import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.HistorySettingsScreen

class HistorySettingsActivity : BaseActivity() {
    @Composable
    override fun Content() {
        HistorySettingsScreen(onBack = ::finish)
    }
}
