package com.karasu256.kboard.ui.activities

import android.content.Intent
import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.ConversionSettingsScreen

class ConversionSettingsActivity : BaseActivity() {
    @Composable
    override fun Content() {
        ConversionSettingsScreen(
            onBack = ::finish,
            onOpenEmail = { startActivity(Intent(this, EmailSettingsActivity::class.java)) },
        )
    }
}
