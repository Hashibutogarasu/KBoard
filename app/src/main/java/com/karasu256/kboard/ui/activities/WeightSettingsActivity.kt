package com.karasu256.kboard.ui.activities

import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.WeightSettingsScreen

class WeightSettingsActivity : BaseActivity() {
    @Composable
    override fun Content() {
        WeightSettingsScreen(onBack = ::finish)
    }
}
